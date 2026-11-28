# Vibeo Max — External Backend Services & Production Blueprints

Vibeo Max's Android client, Firestore Security Rules, and Storage Security Rules have been hardened under a **zero-trust client model**. Operations that cannot be safely trusted to a mobile client require live server-side services (Cloud Functions for Firebase / Cloud Run / Node.js or Go backend using the Firebase Admin SDK).

Until these services are deployed and configured via build environment variables, the Android client **explicitly degrades safely** (never faking payment verification, never self-granting badges/tips, never shipping static TURN passwords, and never faking remote push delivery).

---

## Configuration Variables (Build-Time Non-Secret Endpoints)

Public non-secret endpoints and merchant metadata are exposed to the Android app via `BuildConfig` in `app/build.gradle.kts` (`System.getenv(...)` with safe empty defaults). Configure them in CI/CD or the AI Studio Secrets/Environment panel before building a production release:

| Environment Variable | `BuildConfig` Field | Purpose | Default When Unset |
|---|---|---|---|
| `PAYMENT_VERIFICATION_URL` | `BuildConfig.PAYMENT_VERIFICATION_URL` | HTTPS endpoint that verifies UPI UTRs and writes entitlements | `""` (transactions stay `PENDING_SERVER_VERIFICATION` / `UNVERIFIED`; UI shows manual verification notice) |
| `TURN_CREDENTIAL_ENDPOINT` | `BuildConfig.TURN_CREDENTIAL_ENDPOINT` | HTTPS endpoint issuing short-lived HMAC TURN credentials | `""` (STUN-only WebRTC fallback + user-visible mobile-network warning) |
| `PLATFORM_MERCHANT_UPI_ID` | `BuildConfig.PLATFORM_MERCHANT_UPI_ID` | Verified merchant VPA for UPI intents | `""` (checkout button disabled with clear banner) |
| `PLATFORM_MERCHANT_NAME` | `BuildConfig.PLATFORM_MERCHANT_NAME` | Merchant display name on UPI payment sheet | `"Vibeo Max"` |

> **Security Note:** Never place backend service-account private keys, TURN shared secrets, PSP webhook secrets, or FCM server keys into `.env` or Android `BuildConfig`. Those secrets belong exclusively on the backend server (Secret Manager / Cloud Functions secrets).

---

## Service 1: UPI Payment Verification & Entitlement Service

### Why Required
`firestore.rules` strictly forbids clients from setting `payment_transactions/{txId}.status = "VERIFIED"`, modifying `verifiedAtMs`, activating `isVerified` / `premiumTier` / `boostStatus`, or crediting creator balances.

### Endpoint Contract (`POST ${PAYMENT_VERIFICATION_URL}`)
- **Auth**: `Authorization: Bearer <Firebase ID Token>` (verified via Firebase Admin `auth.verifyIdToken(token)` + App Check header `X-Firebase-AppCheck`).
- **Request Body (`application/json`)**:
  ```json
  {
    "transactionId": "tx_sha256_idempotent_key",
    "utrNumber": "412345678901",
    "amountInr": 199,
    "purpose": "CREATOR_TIP | PREMIUM_TIER | POST_BOOST | VERIFICATION",
    "targetCreatorUid": "uid_optional",
    "targetPostId": "post_id_optional",
    "couponCode": "VIBEO20"
  }
  ```
- **Server-Side Verification Flow**:
  1. Verify Firebase Auth ID token (`uid == transaction.payerUid`) and App Check token.
  2. Read `/payment_transactions/{transactionId}` from Firestore (`ai-studio-android-vibeomax-...`). Ensure idempotency: if already `VERIFIED`, return HTTP `200` with existing receipt without double-crediting.
  3. Validate `couponCode` against server-owned `/coupons/{code}` (expiry, usage cap, eligible SKU) and compute authoritative expected amount.
  4. Query Payment Service Provider (Razorpay / Cashfree / PayU / NPCI UPI reconciliation API) using `utrNumber` + merchant VPA + expected amount.
  5. Inside a **Firestore Transaction**:
     - Update `/payment_transactions/{transactionId}` -> `status = "VERIFIED"`, `verifiedAtMs = FieldValue.serverTimestamp()`, `verifiedBy = "payment-verifier-v1"`, `finalAmountInr = expectedAmount`.
     - Grant entitlement atomically:
       - `CREATOR_TIP`: increment creator ledger `/creator_ledgers/{targetCreatorUid}`.
       - `PREMIUM_TIER`: set `/users/{uid}.premiumTier` and `premiumExpiresAtMs`.
       - `POST_BOOST`: set `/shared_posts/{targetPostId}.boostStatus = "ACTIVE"` and `boostExpiresAtMs`.
       - `VERIFICATION`: set `/users/{uid}.isVerified = true` and mirror to `/directory_profiles/{username}.isVerified = true`.
- **Response (`200 OK`)**:
  ```json
  {
    "transactionId": "tx_...",
    "status": "VERIFIED",
    "entitlementGranted": true,
    "verifiedAtMs": 1763541200000
  }
  ```

---

## Service 2: Ephemeral WebRTC TURN Credential Service

### Why Required
Symmetric NATs and carrier-grade mobile networks block STUN-only P2P WebRTC media. Embedding static TURN passwords in an APK exposes the relay to bandwidth abuse.

### Endpoint Contract (`GET ${TURN_CREDENTIAL_ENDPOINT}`)
- **Auth**: `Authorization: Bearer <Firebase ID Token>` + `X-Firebase-AppCheck`.
- **Server Implementation**:
  - Uses RFC 5766 / coturn `use-auth-secret` time-limited REST mechanism (or Cloudflare Calls / Twilio NTS / Metered TURN API).
  - Generates `username = "${Math.floor(Date.now()/1000) + 3600}:${uid}"` and `credential = base64(HMAC-SHA1(TURN_SHARED_SECRET, username))`.
- **Response (`200 OK`)**:
  ```json
  {
    "ttlSeconds": 3600,
    "iceServers": [
      { "urls": ["stun:stun.vibeomax.example:3478"] },
      {
        "urls": [
          "turn:turn.vibeomax.example:3478?transport=udp",
          "turns:turn.vibeomax.example:5349?transport=tcp"
        ],
        "username": "1763544800:uid_abc",
        "credential": "base64_hmac_token"
      }
    ]
  }
  ```
- **Client Consumption**: `VibeoWebRtcCallManager.refreshTurnCredentialsIfConfigured()` fetches and caches these ICE servers before `PeerConnection` creation.

---

## Service 3: FCM Remote Push Notification Fan-Out Worker

### Why Required
Clients cannot hold Firebase Cloud Messaging server credentials or send pushes directly to other devices.

### Firestore Triggers (Cloud Functions v2)
1. **`onMessageCreated`** (`shared_messages/{messageId}`):
   - Checks recipient's `/users/{recipientUid}/blocked_users/{senderUid}` and `restricted_users`. If blocked, abort.
   - Reads tokens from `/users/{recipientUid}/fcm_tokens/*`.
   - Checks `/users/{recipientUid}.notificationPreviewsEnabled`; redacts `body` to `"New message"` if disabled.
   - Sends FCM data+notification payload with `channelId = "vibeo_messages"`, `deepLinkType = "dm"`, `threadId = message.threadId`.
   - Deletes stale tokens when FCM returns `messaging/registration-token-not-registered`.
2. **`onCallRoomCreated`** (`call_rooms/{callId}`):
   - Sends **high-priority data-only** FCM message (`android.priority = "high"`, `ttl = 30s`) to `calleeUid`'s tokens with `deepLinkType = "call"`, `callId`, `callerUsername`, `isVideo` so incoming calls wake backgrounded devices cleanly.
3. **`onActivityNotificationCreated`** (`users/{uid}/notifications/{notifId}`):
   - Sends notification to `vibeo_social` channel with `deepLinkType = "post" | "profile" | "activity"`.

---

## Service 4: Admin Authority Provisioning (`/admins/{uid}`)

### Why Required
`firestore.rules` authorizes administrative actions (`app_config`, `moderation_actions`, `payment_transactions` verification, `reports` resolution, and moderation reads) strictly via membership in `/admins/{uid}` (`exists(/databases/$(database)/documents/admins/$(request.auth.uid))`), which denies all client writes. See `docs/engineering/ADMIN_SETUP.md` for Console setup steps.

### Provisioning Script (Run Only by Infrastructure Operators)
```javascript
// Admin SDK script targeting named database ai-studio-android-vibeomax-6602c85d-cb12-47d7-8eaf-bd77c85fa66c
await db.collection('admins').doc(targetUid).set({
  role: 'SUPER_ADMIN',
  grantedAtMs: Date.now(),
  grantedBy: 'ops-cli'
});
```

---

## Service 5: Scheduled Cleanup & Authoritative Counter Aggregation

### Recommended Cloud Functions
1. **Expired Story Archival/Purge (Hourly Cron)**: Query `shared_stories` where `isHighlight == false && expiresAt < now`, delete Firestore docs and corresponding Storage objects under `stories/{uid}/...`.
2. **Stale Call Room Cleanup (Every 15 Minutes)**: Mark `call_rooms` stuck in `RINGING` or `CONNECTING` for > 2 minutes as `FAILED`.
3. **Authoritative Engagement Counters**: Aggregate `shared_posts/{postId}/likes/{uid}`, `saves/{uid}`, and `shared_comments` counts server-side into summary fields to eliminate client counter drift.
4. **Full Storage Sweep on Account Deletion**: Trigger on `/users/{uid}` deletion to recursively remove any orphaned Firebase Storage prefixes (`posts/{uid}/`, `stories/{uid}/`, `avatars/{uid}/`, `private_media/{uid}/`) and revoke Firebase Auth refresh tokens.

---

## Service 6: External Static Media Dependency (Unsplash)

- **Default fallback avatar & preset avatars:** `VibeoConstants.DEFAULT_AVATAR_URL` (`app/src/main/java/com/example/data/model/VibeoConstants.kt`) and avatar preset lists in `AuthScreen.kt` / `GlobalModalsAndSheets.kt` reference `https://images.unsplash.com/...` URLs loaded at runtime via Coil.
- **Operational risk:** If Unsplash is unreachable, rate-limited, or alters/removes a photo URL, fallback avatars fail to load until replaced with bundled local drawables (`res/drawable`) or first-party Firebase Storage assets.
