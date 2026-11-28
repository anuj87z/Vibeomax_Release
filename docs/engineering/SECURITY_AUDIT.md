# Vibeo Max — Security Audit & Remediation Report

## 1. Threat Model & Security Posture

Vibeo Max operates under a **zero-trust mobile client** assumption: any APK can be decompiled, rooted, or instrumented, and any client-originated Firestore/Storage request can be crafted arbitrarily by an attacker holding a valid Firebase Auth ID token. Consequently, **every authorization boundary, state invariant, and financial entitlement MUST be enforced in `firestore.rules`, `storage.rules`, and server-side Admin SDK services**, never merely in Jetpack Compose UI visibility checks.

---

## 2. Critical & High-Severity Findings Remediated (C1–C12)

| ID | Severity | Vulnerability Found in Baseline | Remediation Implemented | Status |
|---|---|---|---|---|
| **C1** | Critical | Client could set `isVerified = true`, `premiumTier`, or `payment_transactions.status = "VERIFIED"` directly from app code | Locked `firestore.rules` so clients can only create `PENDING_SERVER_VERIFICATION`, `UNVERIFIED`, or `FAILED` transactions and cannot modify `isVerified`, `isProCreator`, `premiumTier`, `verifiedUtrNumber`, or `isSpotlightBoosted`. Removed client-side `isVerified = true` self-activation in `VibeoMaxViewModel`. | **FIXED & VERIFIED** |
| **C2** | Critical | Hardcoded personal UPI ID (`8269206563@fam`) in production UI/models/tests | Removed every occurrence from production code & tests (verified zero matches via grep). Replaced with `BuildConfig.PLATFORM_MERCHANT_UPI_ID` / `PLATFORM_MERCHANT_NAME`; checkout disables cleanly when unconfigured. | **FIXED & VERIFIED** |
| **C3** | Critical | Client-side coupon discounts reduced payment amount locally before verification | Coupons are now forwarded verbatim (`couponCode`) to the backend payment verifier without client-side price tampering. | **FIXED & VERIFIED** |
| **C4** | Critical | Public `/directory_profiles` exposed sensitive PII (`email`, `phone`, wallet/UPI details, private prefs) and allowed unbounded listing | Added strict `toDirectoryCreateMap()` / `toDirectoryUpdateMap()` allowlists in `VibeoModels.kt` & `UserRepository.kt`; enforced field blocklist and `request.query.limit <= 25` anti-enumeration cap in `firestore.rules` + bounded prefix search in `UserRepository.searchDirectoryByPrefix()`. | **FIXED & VERIFIED** |
| **C5** | Critical | Weak/plain PIN handling without KDF or brute-force lockout | Implemented `PinSecurityHelper` using **PBKDF2WithHmacSHA256** (100,000 iterations, random 16-byte salt, constant-time comparison) + progressive failed-attempt lockout in `SecurityHelpers.kt`. | **FIXED & VERIFIED** |
| **C6** | Critical | Admin privilege escalation / OTA release config stored inside publicly writable directory namespace | Migrated OTA config to `/app_config/ota_release` (read-only for users, writable only by `isAdmin()`). `isAdmin()` checks server/console-managed `/admins/{uid}` (`exists(/databases/$(database)/documents/admins/$(request.auth.uid))`, client writes denied). | **FIXED & VERIFIED** |
| **C7** | High | Permissive `storage.rules` allowing unauthenticated access, unrestricted MIME types, or default-open story reads when metadata is missing | Hardened `storage.rules` with authenticated reads, strict MIME allowlists (`image/*`, `video/*`, `audio/*` per path), size caps, owner-only writes, and default-DENY `/stories/{userId}/**` requiring explicit `visibility == 'PUBLIC'` or allowlisted viewer (residual risk: client-supplied `contentType` is spoofable without server-side magic-byte inspection). | **FIXED & VERIFIED** |
| **C8** | High | Direct default-database `Firebase.firestore` / `FirebaseFirestore.getInstance()` calls bypassing the named database | Audited and migrated all data access to `R.string.firestore_database_id` (`ai-studio-android-vibeomax-6602c85d-cb12-47d7-8eaf-bd77c85fa66c`). Zero raw default-DB calls remain in `app/src/main/java`. | **FIXED & VERIFIED** |
| **C9** | High | `call_rooms` allowed either party to overwrite the other's SDP/ICE fields or revive terminated calls | Locked `firestore.rules` `/call_rooms/{callId}` with caller/callee field-level isolation and immutable terminal states (`ENDED`, `DECLINED`, `REJECTED`, `BUSY`, `FAILED`); paired with `CallStateMachine` & `CallSessionCoordinator`. | **FIXED & VERIFIED** |
| **C10** | High | Private account posts/stories and blocked users were not enforced on read rules | Added `canReadOwnerContent(ownerUid)`, `isOwnerAccountPublic(ownerUid)`, `isFollowingOwner(ownerUid)`, and `!isEitherBlocked(...)` across `shared_posts`, `shared_stories`, `shared_media`, and `shared_visitors` read rules + `isPrivateAuthor` tagging and followed-creator queries in repositories. | **FIXED & VERIFIED** |
| **C11** | High | FCM tokens not revoked on sign-out, enabling cross-account notification leakage on shared devices | Added `FcmTokenRepository` storing tokens in `/users/{uid}/fcm_tokens/{deviceId}` and explicitly unregistering the current device token before `Firebase.auth.signOut()` in `AuthScreen.kt`. | **FIXED & VERIFIED** |
| **C12** | Medium | Notification previews exposed private DM text on lock screens; no block/restrict/report/account-deletion workflows | Added `showNotificationPreviews` redaction in `VibeoNotificationManager`, full Block/Restrict/Report/Follow Requests UI & repositories, and permanent Account Deletion (deletes profile/posts/stories/comments/follows/media/local caches & anonymizes sent DMs). Note (Issue 5.3): `VibeoMaxViewModel.toxicKeywords` is a client-side UX helper only and provides zero server-side moderation enforcement. | **FIXED & VERIFIED** |

---

## 3. Firestore Rules Authorization Matrix (`firestore.rules`)

All rules default-deny unmatched paths (`match /{document=**} { allow read, write: if false; }`) and require `request.auth != null` on every authenticated collection:

| Collection Path | Create | Read | Update | Delete |
|---|---|---|---|---|
| `/users/{userId}` | Owner (`uid == userId`), no privileged fields | Owner or `isAdmin()` | Owner (privileged fields immutable) or `isAdmin()` | Owner or `isAdmin()` |
| `/users/{userId}/{subcollection}/*` | Owner | Owner or `isAdmin()` | Owner (or denied on `blocked_users`/`restricted_users`) | Owner or `isAdmin()` |
| `/directory_profiles/{username}` | Owner (`userId == uid`), PII-free allowlist | `get`: Signed-in; `list`: `request.query.limit <= 25` or `isAdmin()` | Owner (`userId` immutable, PII-free) or `isAdmin()` | Owner or `isAdmin()` |
| `/shared_posts/{postId}` | Author (`userId == uid`), zero fake counters, `isPrivateAuthor` matches private account | `get`: Owner, `isAdmin()`, or `!isEitherBlocked` & (Public or Follower); `list`: Admin, Owner, `isPrivateAuthor == false`, or `!isEitherBlocked` & (Public or Follower) | Author (metadata allowlist), atomic `/likes`/`/views`, or `isAdmin()` | Author or `isAdmin()` |
| `/shared_posts/{postId}/likes/{uid}` | Owner (`uid == auth.uid`) & not blocked | Signed-in user | Denied | Owner or `isAdmin()` |
| `/shared_posts/{postId}/saves/{uid}` | Owner (`uid == auth.uid`) | Owner or `isAdmin()` | Denied | Owner or `isAdmin()` |
| `/shared_stories/{storyId}` | Author (`userId == uid`), <= 25h TTL, `isPrivateAuthor` enforced | `get`: Owner, `isAdmin()`, or `!isEitherBlocked` & (Public or Follower) & unexpired & Close Friends check; `list`: filtered public/CF/owner/followed queries | Author (metadata) or atomic `/poll_votes` or `isAdmin()` | Author or `isAdmin()` |
| `/shared_media/{mediaId}` | Uploader (`uploaderUid == uid`), `isPrivate == true` if private account | `get`: Uploader, `isAdmin()`, or `!isEitherBlocked` & (public+visible or allowlisted); `list`: filtered public/allowlisted/owner/followed | Uploader or `isAdmin()` | Uploader or `isAdmin()` |
| `/shared_visitors/{visitId}` | Visitor (`visitorUid == uid`) & not blocked | `get`: Admin, or participant & `!isEitherBlocked`; `list`: Admin, target owner, or visitor & `!isEitherBlocked(targetUid)` | Visitor (`visitorUid == uid`) | Target, Visitor, or `isAdmin()` |
| `/shared_comments/{commentId}` | Author (`userId == uid`) & post exists & not blocked | Signed-in user | Author (edit), Post Owner (pin only), atomic like, or `isAdmin()` | Author, Post Owner, or `isAdmin()` |
| `/conversations/{threadId}` | Initiator in `participantUids` & not blocked | Participant or `isAdmin()` | Participant (recipient-only accept, block guard) or `isAdmin()` | `isAdmin()` ONLY |
| `/shared_messages/{messageId}` | Sender in `participantUids` & conversation exists & not blocked | Participant or `isAdmin()` | Sender (edit/delete/anonymize), Recipient (seen/delivery/category), Participant (reaction), or `isAdmin()` | Sender or `isAdmin()` |
| `/call_rooms/{callId}` | Caller (`callerUid == uid`) & not blocked | Participant or `isAdmin()` | Role-isolated SDP/ICE; terminal states locked | Caller or `isAdmin()` |
| `/follow_requests/{requestId}` | Requester (`requesterUid == uid`), `PENDING`, not blocked | Requester, Target, or `isAdmin()` | Target (`ACCEPTED`/`DECLINED`) or `isAdmin()` | Requester, Target, or `isAdmin()` |
| `/payment_transactions/{txId}` | Payer (`payerUid == uid`), `status in ['PENDING_SERVER_VERIFICATION', 'UNVERIFIED', 'FAILED']` | Payer, Recipient, or `isAdmin()` | `isAdmin()` ONLY | `isAdmin()` ONLY |
| `/reports/{reportId}` | Reporter (`reporterUid == uid`), `status == 'OPEN'` | Reporter or `isAdmin()` | `isAdmin()` ONLY | `isAdmin()` ONLY |
| `/moderation_actions/{actionId}` | `isAdmin()` ONLY | `isAdmin()` ONLY | `isAdmin()` ONLY | `isAdmin()` ONLY |
| `/app_config/{docId}` | `isAdmin()` ONLY | `get`: Signed-in; `list`: Denied | `isAdmin()` ONLY | `isAdmin()` ONLY |
| `/admins/{uid}` | Denied (Console / Admin SDK only) | `get`: Self (`auth.uid == uid`); `list`: Denied | Denied | Denied |

**Deployment Status**: Verified **16/16 PASS** against the local Firebase Firestore Emulator (`firestore.test.js`), **1/1 PASS** against the local Firebase Storage Emulator (`storage.test.js`), and `firestore.rules` deployed via `deploy_firebase`.

---

## 4. Static Security Grep Verification

Zero violations were found across `app/src/main/java` for prohibited patterns:
- `signInAnonymously` — **0 matches**
- `signInWithEmailAndPassword` — **0 matches**
- `Firebase.firestore` / `FirebaseFirestore.getInstance()` (without named DB) — **0 matches**
- `8269206563@fam` — **0 matches**
- Hardcoded Google API keys (`AIza[0-9A-Za-z_-]{35}`) — **0 matches**

---

## 5. Remaining Production Prerequisites (Server-Side)

1. Deploy `PAYMENT_VERIFICATION_URL` server endpoint (Admin SDK) matching `docs/engineering/PAYMENT_BACKEND_CONTRACT.md` to reconcile UPI UTRs and grant verified entitlements.
2. Deploy `TURN_CREDENTIAL_ENDPOINT` for ephemeral HMAC TURN relays (STUN-only fails behind symmetric carrier NAT).
3. Deploy Cloud Functions FCM fan-out workers matching `docs/engineering/PUSH_FUNCTION_SPEC.md` reading `/users/{uid}/fcm_tokens/*`.
4. Provision production operator accounts via `/admins/{uid}` per `docs/engineering/ADMIN_SETUP.md`.
5. Enable Firebase App Check Play Integrity enforcement in the Firebase Console once the release SHA-256 signing certificate is registered in Play Console.
6. Deploy `storage.rules` (`firebase deploy --only storage`) alongside `firestore.rules`.
