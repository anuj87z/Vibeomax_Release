# Vibeo Max — Critical & High-Priority Security Remediation Report

**App Package / ID:** `com.aistudio.vibeomax.vxmkqp` (`namespace = "com.example"`)  
**Firestore Named Database:** `ai-studio-android-vibeomax-6602c85d-cb12-47d7-8eaf-bd77c85fa66c`  
**Scope:** Security & reliability remediation across Firebase Storage, Cloud Firestore, Media Validation, Payment Verification, Push Notifications (FCM), WebRTC/TURN, and ViewModel/Coordinator architecture.

---

## 1. Confirmed Audit Findings & Resolutions

| # | Audit Area | Severity | Root Cause Found in Source | Remediation Implemented |
|---|------------|----------|----------------------------|-------------------------|
| 1 | **Firebase Storage Privacy (`storage.rules`)** | Critical | `/posts/{userId}/{allPaths=**}` allowed `read` to any signed-in user regardless of private-account status; pre-publish backup uploads in `VibeoMusicEngine.kt` lacked private visibility metadata. | Default-deny non-`PUBLIC` reads on `/posts/{userId}/**` and `/stories/{userId}/**`; writes now require `visibility in ['PUBLIC', 'PRIVATE']` (and `visibility == 'PRIVATE'` under `/private_media/`). `MediaRepository` attaches explicit `visibility` metadata to all post, reel, thumbnail, story, and private-media uploads; speculative backups in `VibeoMusicEngine.kt` force `isPrivateAuthor = true`. |
| 2 | **Firestore `shared_posts` & `shared_stories` Authorization** | Critical | Owner post updates could flip `isPrivateAuthor = false` while `isPrivateAccount == true`; engagement subcollections (`likes`, `saves`, `views`, `poll_votes`) and counter updates lacked `canReadOwnerContent(...)` checks; `StoryRepository.observeStories()` omitted `expiresAt > now` on followed-creator queries. | Hardened `firestore.rules` across `shared_posts`, `shared_stories`, and all subcollections with `canReadOwnerContent(...)` and `isOwnerAccountPublic(...)`; reordered `affectedKeys().hasOnly(...)` guards before cross-document reads to stay below Firestore's 1000-expression evaluation limit. Aligned `StoryRepository` query with `whereGreaterThan("expiresAt", nowTs)`. |
| 3 | **Private-Account Self-Follow Bypass & Graph Exposure (`shared_follows`)** | Critical | `shared_follows` `allow create` permitted any signed-in user to create a follow edge directly to a private account without approval; `FollowRepository` wrote double-underscore IDs (`${uid}__${targetUid}`) while rules checked single underscore (`${uid}_${targetUid}`); `VibeoMaxViewModel.listenToCloudFollows()` issued an unfiltered collection query. | Enforced canonical `${followerUid}_${targetUid}` document IDs and restricted self-follow `create` to `isOwnerAccountPublic(targetUid)` in `firestore.rules` (private accounts require approved follow requests). Unified `FollowRepository` edge IDs to `${uid}_${targetUid}`. Scoped `shared_follows` `get`/`list` rules and ViewModel/Repository listeners to `followerUid == uid` and `targetUid == uid`. |
| 4 | **Comments Privacy & Duplicate Cloud Writes (`shared_comments`)** | High | `shared_comments` `list`/`create`/`update` and `likes` lacked parent-post privacy & block checks; `VibeoMaxViewModel` queried unfiltered `shared_comments`, duplicated comment writes on `submitComment`, and accidentally called `addComment` on `toggleCommentLike` and `togglePinComment`. | Added `isPrivatePost` to `CommentItem` and enforced parent-post `canReadOwnerContent(...)` and `isPrivatePost` parity in `firestore.rules`. Scoped global comment listeners to `whereEqualTo("isPrivatePost", false)` and added post-scoped `observeCommentsForPost(postId)`. Fixed ViewModel to call `commentRepository.addComment`, `toggleCommentLike`, and `toggleCommentPin` directly. |
| 5 | **Blocked-User Consistency (`directory_profiles` & Content)** | High | `directory_profiles/{username}` `get` did not check bidirectional blocks; multi-author feed `list` queries cannot perform per-doc `exists()` block lookups in Firestore rules. | Added `!isEitherBlocked(existing().userId)` on `directory_profiles` `get` (owner/admin exempt). Enforced bidirectional block checks on all `get`, creator-scoped `list`, comment, engagement, message, and call operations; preserved global public feed (`isPrivateAuthor == false`) with client-side block filtering via `SafetyPrivacyCoordinator`. |
| 6 | **Orphan Media Cleanup on Delete** | High | Deleting a post, story, or account left Storage blobs (especially `private_media/{uid}/**`, video thumbnails, voiceover audio, and nested prefixes) orphaned. | Updated `PostRepository.deletePost(...)`, `StoryRepository.deleteStory(...)`, and `AccountDeletionRepository.deleteCurrentAccountData()` to delete all referenced Storage blobs, recursive storage prefixes (including `private_media/{uid}`), `shared_media` docs, and reverse social/notification/visitor edges. |
| 7 | **Media Upload Validation & Retry Safety** | High | Validation relied on client-declared MIME type alone; retries attempted to re-run permanent auth/validation/cancellation errors. | Added pre-upload binary magic-byte inspection (`MediaRepository.validateMagicBytes` / `validateFileMagicBytes`) rejecting spoofed SVG/HTML/XML/ELF/PE/ZIP-APK payloads and cross-format mismatches across JPEG, PNG, WEBP, MP4/MOV, WebM, MP3, AAC, OGG, WAV. Classified permanent vs transient errors via `isRetryableStorageError()`. |
| 8 | **Payment Verification Integrity (`PaymentRepository`)** | Critical | `isPaymentBackendConfigured()` accepted non-HTTPS URLs; unknown `purpose` silently defaulted to `"CREATOR_TIP"`; backend JSON validation checked minimal fields; post-verify Firestore re-read checked only status/payerUid. | Enforced `https://`-only payment backend URLs. Rejected invalid `purpose` with `IllegalArgumentException` and required valid UTR when locally confirmed. Added `validateBackendVerificationResponse(...)` checking `verified == true`, `status == "VERIFIED"`, `txId`, `amountInr`, `currency == "INR"`, `purpose`, and `payeeUpiId`. Expanded Firestore re-read to verify full field parity. Without a deployed backend, payments stay honestly `PENDING_SERVER_VERIFICATION` and never grant client-side entitlements. |
| 9 | **Push Notifications (FCM Client Infrastructure)** | High | Missing `firebase-messaging` dependency, `FirebaseMessagingService`, sign-in token sync, and duplicate notification suppression. | Added `firebase-messaging` under Firebase BOM, registered non-exported `VibeoFirebaseMessagingService` in `AndroidManifest.xml`, synced tokens on sign-in (`syncCurrentToken`) and refresh (`onNewToken`), cleaned up tokens on logout (`signOutVibeo`), and added bounded 128-entry / 60s TTL deduplication in `VibeoNotificationManager`. |
| 10 | **WebRTC & TURN Reliability / Renegotiation** | High | `isTurnConfigured()` accepted `http://`; `refreshTurnCredentialsIfConfigured()` swallowed `CancellationException`; `pendingRemoteCandidates` was unsynchronized across WebRTC native threads; no `ConnectivityManager.NetworkCallback` handled Wi-Fi/Cellular handoff; caller ICE restart overwrote `call_rooms/{callId}` via `createOutgoingCallRoom`, and callee ignored renegotiated `offerSdp`. | Enforced `https://`-only TURN endpoint checks; rethrew `CancellationException`; synchronized ICE candidate queue with `iceCandidatesLock`; added `ConnectivityManager.NetworkCallback` with clean teardown in `stopSession()`; switched caller renegotiation to `publishOfferSdp()`; added callee renegotiation (`lastProcessedOfferSdp` -> `applyRemoteOfferAndCreateAnswer` -> `publishAnswerSdp`) in `CallSessionCoordinator`. |

---

## 2. Known Architectural Limitations & Required Backend Contracts

Because Firebase Storage rules **cannot query a named Firestore database** (`firestore.get()` only addresses `(default)`), and because payment settlement, malware scanning, remote push fan-out, and ephemeral TURN credentials require server-side secrets, the following backend endpoints/functions are required for full production scale. The Android client enforces fail-closed behavior until these services are deployed.

### 2.1 Private Media Access (Named-DB Storage Limitation & Signed-URL / Allowlist Sync)
- **Limitation:** Firebase Storage rules for `/posts/{userId}/**`, `/stories/{userId}/**`, and `/private_media/{userId}/**` enforce default-deny on non-`PUBLIC` files using custom metadata (`visibility`, `allowedUids`). Static `allowedUids` does not automatically update when a user unfollows or gets blocked.
- **Required Backend Service (Cloud Functions / Cloud Run + Admin SDK):**
  - **Option A (Recommended — Short-Lived Signed URLs):**
    - `POST https://<api-host>/v1/media/signed-url` (`Authorization: Bearer <Firebase ID Token>`)
    - Request: `{ "storagePath": "posts/<ownerUid>/<file>", "postId": "<postId>" }`
    - Server checks named Firestore DB (`ai-studio-android-vibeomax-6602c85d-cb12-47d7-8eaf-bd77c85fa66c`): verifies caller is not blocked (`blocks` / `blocked_by`), and if `owner.isPrivateAccount == true`, verifies `shared_follows/{callerUid}_{ownerUid}` exists with `isFollowing == true`.
    - Response: `{ "signedUrl": "https://storage.googleapis.com/...", "expiresAtEpochMs": 1700000000000 }` (TTL <= 15 minutes).
  - **Option B (Metadata Sync Trigger):** Cloud Function triggers on `shared_follows` and `blocks` writes to recompute `allowedUids` custom metadata on private objects (bounded by Storage 8 KB custom metadata limit).

### 2.2 Server-Side Media Content & Malware Validation
- **Limitation:** Client magic-byte validation and Storage rules (`contentType` + `size`) cannot guarantee deep file-content safety against crafted polyglots or malware.
- **Required Cloud Function (`onObjectFinalized`):**
  1. Stream the uploaded object from Cloud Storage, inspect file magic bytes (`file-type`) and transcode/re-encode images/videos to strip EXIF/polyglot payloads.
  2. Scan via ClamAV / Cloud Malware Scanning API.
  3. On failure, delete the object and mark `shared_media/{mediaId}.status = "QUARANTINED"`.

### 2.3 Legacy Data Backfill Runbook (Strict Default-Deny Policy)
Strict default-deny is enforced immediately for all private media and documents. Existing legacy objects/documents uploaded prior to this remediation may lack required fields (`visibility`, `isPrivateAuthor`, `isPrivatePost`, canonical `${followerUid}_${targetUid}` IDs):
1. **Storage Backfill Script (Admin SDK):** Iterate `posts/{uid}/**` and `stories/{uid}/**`. Look up `users/{uid}.isPrivateAccount` in named Firestore DB. Set custom metadata `visibility = isPrivateAccount ? "PRIVATE" : "PUBLIC"` (preserving `CLOSE_FRIENDS` for close-friends stories).
2. **Firestore Backfill Script (Admin SDK):**
   - `shared_posts`: Backfill `isPrivateAuthor` from `users/{userId}.isPrivateAccount`.
   - `shared_comments`: Backfill `isPrivatePost` from parent `shared_posts/{postId}.isPrivateAuthor`.
   - `shared_follows`: Migrate any legacy `${followerUid}__${targetUid}` (double underscore) docs to canonical `${followerUid}_${targetUid}` and delete old IDs.

### 2.4 Payment Verification Backend Contract (`PAYMENT_VERIFICATION_URL`)
- **Configuration:** Set `PAYMENT_VERIFICATION_URL=https://<your-domain>/v1/payments/verify-upi` in AI Studio Secrets (cleartext `http://` is rejected).
- **Request:** `POST` with `Authorization: Bearer <Firebase ID Token>` and JSON body:
  ```json
  {
    "txId": "tx_<sha256_24>",
    "purpose": "VERIFIED_BADGE | CREATOR_TIP | COLOR_CUSTOMIZATION | SPOTLIGHT_BOOST",
    "amountInr": 99,
    "currency": "INR",
    "utrNumber": "412345678901",
    "payeeUpiId": "merchant@okaxis",
    "recipientUid": "<optional_creator_uid>",
    "postId": "<optional_post_id>"
  }
  ```
- **Server Responsibility:** Verify Firebase ID token, query bank/PSP settlement ledger for `utrNumber` matching exact `amountInr`, `currency == "INR"`, and `payeeUpiId`, enforce idempotency on `utrNumber` + `txId`, atomically update `payment_transactions/{txId}.status = "VERIFIED"` and grant user entitlements via Admin SDK, then return:
  ```json
  {
    "verified": true,
    "status": "VERIFIED",
    "txId": "tx_<sha256_24>",
    "amountInr": 99,
    "currency": "INR",
    "purpose": "VERIFIED_BADGE",
    "payeeUpiId": "merchant@okaxis"
  }
  ```

### 2.5 Remote Push Notification Dispatcher Contract (FCM)
- **Client State:** Tokens are synced to `/users/{uid}/fcm_tokens/{deviceId}` on sign-in and refresh, and deleted on logout. Incoming pushes are parsed by `VibeoFirebaseMessagingService` and deduplicated in `VibeoNotificationManager`.
- **Required Backend Trigger:** Cloud Function triggers on `shared_messages`, `shared_notifications`, and `call_rooms` create events -> reads target `/users/{targetUid}/fcm_tokens` -> sends FCM **data-only** messages via Firebase Admin Messaging SDK with keys:
  - `type`: `CHAT | CALL | SOCIAL | SYSTEM`
  - `dedupKey`: unique event/message ID
  - `title`, `body`, plus route fields (`threadId`, `peerUsername`, `callId`, `callerUsername`, `isVideo`, `postId`, `username`).

### 2.6 Ephemeral TURN Credential Service Contract (`TURN_CREDENTIAL_ENDPOINT`)
- **Configuration:** Set `TURN_CREDENTIAL_ENDPOINT=https://<your-domain>/v1/webrtc/turn-credentials` in AI Studio Secrets (cleartext `http://` is rejected; permanent TURN credentials are never embedded in the APK).
- **Request:** `GET` with `Authorization: Bearer <Firebase ID Token>`.
- **Response:** Short-lived HMAC-SHA1 COTURN / Cloudflare Calls / Twilio NTS credentials:
  ```json
  {
    "iceServers": [
      {
        "url": "turns:turn.example.com:5349?transport=tcp",
        "username": "1732200000:<uid>",
        "credential": "<ephemeral_hmac_credential>"
      }
    ]
  }
  ```
- **Without TURN:** Calls operate in STUN-only mode and transparently notify users that connections may fail across symmetric NAT / strict carrier firewalls.

---

## 3. Verification Matrix

- **Firestore Security Rules Deployment:** Deployed to project via `deploy_firebase` (Succeeded).
- **Firestore Emulator Suite (`firestore.test.js`):** **17 / 17 PASS** (0 failed) — covers public reads, private owner/follower/non-follower reads, bidirectional blocked-user get/list denial, self-follow bypass prevention, private post/story/comment authorization, and unauthorized write denial.
- **Storage Emulator Suite (`storage.test.js`):** **5 / 5 PASS** (0 failed) — covers public media read, private/allowlisted media read & non-allowlisted denial, unauthorized upload path/MIME/size denial, and unauthorized media deletion denial.
- **Static Security Pattern Audit:** 0 hardcoded API keys, 0 `signInAnonymously()` calls, 0 cleartext backend endpoints.
- **Debug Compilation (`compile_applet`):** Succeeded (0 errors).
- **JVM & Robolectric Unit Tests (`gradle :app:testDebugUnitTest`):** **71 PASSED, 0 FAILED, 0 ERRORS**, 3 skipped (emulator-gated `VibeoMaxRepositoryRuleTest`):
  - `CallStateMachineTest`: 6/6 PASS (including HTTPS-only TURN enforcement)
  - `PaymentMediaAndNotificationTest`: 15/15 PASS (including HTTPS payment backend check, forged payment response rejection, magic-byte & spoofing validation, storage retry classification, post/story visibility, and notification deduplication)
  - `VibeoSecurityAndArchitectureTest`: 10/10 PASS
  - `ExampleRobolectricTest`: 33/33 PASS
  - `VibeoAiRecommendationTest`: 5/5 PASS
  - `VibeoLocalDatabaseMigrationTest`: 1/1 PASS
  - `ExampleUnitTest`: 1/1 PASS
- **Release R8 Build (`gradle :app:assembleRelease`):** Verification in progress.
