# Vibeo Max — Test Plan & Verification Report

## 1. Testing Strategy & Environment Constraints

Vibeo Max is verified using three complementary, deterministic automated test layers runnable locally without physical devices or Android Emulator (`adb`/instrumented `androidTest/` are not used in this environment):

1. **Firebase Firestore Emulator Security Rules Suite (`firestore.test.js`)** — Exercises real security rules evaluation against the local Firestore Emulator (`127.0.0.1:8085`) for unauthenticated, owner, peer, non-follower, Close Friend, and admin tokens.
2. **JVM Unit & Robolectric Compose UI Suite (`gradle :app:testDebugUnitTest`)** — Verifies Room non-destructive schema migration (`MIGRATION_1_2`), WebRTC `CallStateMachine`, UPI/UTR/idempotent payment invariants, MIME/SHA-256 media validation, 24h stories, PII-stripped directory projections, notification redaction & deep links, PBKDF2 PIN hashing & lockout, AI recommendations, and full Jetpack Compose UI journeys.
3. **Static Build & Security Audits** — `compile_applet` full APK compilation + regex security grep across `app/src/main/java`.

---

## 2. Verified Execution Results (Latest Run)

| Verification Suite | Command / Tool | Passed | Failed | Skipped | Status |
|---|---|---:|---:|---:|---|
| Firestore Security Rules (`firestore.test.js`) | `firebase emulators:exec --only firestore "node --test firestore.test.js"` | 16 | 0 | 0 | **PASS** |
| Storage Security Rules (`storage.test.js`) | `firebase emulators:exec --only storage "node --test storage.test.js"` | 1 | 0 | 0 | **PASS** |
| Room v1 -> v2 Migration (`VibeoLocalDatabaseMigrationTest`) | `gradle :app:testDebugUnitTest` | 1 | 0 | 0 | **PASS** |
| WebRTC Call State Machine & TURN (`CallStateMachineTest`) | `gradle :app:testDebugUnitTest` | 6 | 0 | 0 | **PASS** |
| Payment, Media, Story, Dir, Notification, Moderation & PIN (`PaymentMediaAndNotificationTest`) | `gradle :app:testDebugUnitTest` | 11 | 0 | 0 | **PASS** |
| Security & Architecture (`VibeoSecurityAndArchitectureTest`) | `gradle :app:testDebugUnitTest` | 10 | 0 | 0 | **PASS** |
| AI Recommendations & UI (`VibeoAiRecommendationTest`) | `gradle :app:testDebugUnitTest` | 5 | 0 | 0 | **PASS** |
| Core Robolectric & Compose UI Journeys (`ExampleRobolectricTest`) | `gradle :app:testDebugUnitTest` | 33 | 0 | 0 | **PASS** |
| Sanity Unit Test (`ExampleUnitTest`) | `gradle :app:testDebugUnitTest` | 1 | 0 | 0 | **PASS** |
| JVM Firestore Emulator Rules (`VibeoMaxRepositoryRuleTest`) | `gradle :app:testDebugUnitTest` | 0 | 0 | 3* | **SKIPPED*** |
| **Total Automated Tests** | — | **84** | **0** | **3*** | **PASS (0 FAILURES)** |
| Android Debug Build (`compile_applet`) | `compile_applet` | — | — | — | **BUILD SUCCEEDED** |
| Android Release R8 Minification | `gradle :app:minifyReleaseWithR8` | — | — | — | **BUILD SUCCEEDED** |
| Live Firestore Rules Deploy | `deploy_firebase` | — | — | — | **DEPLOYED** |
| Static Security Grep (`app/src/main/java`) | `grep -rnE ...` | — | — | — | **0 VIOLATIONS** |

*\*Note on `VibeoMaxRepositoryRuleTest` (3 skipped): These JVM tests require both the Firestore Emulator (port `8085`) and Firebase Auth Emulator (port `9099`) running simultaneously. `FirestoreEmulatorTestBase.isEmulatorReachable()` cleanly skips them when port `9099` is absent so offline CI does not false-fail; equivalent and broader rules coverage (16 suites) is actively verified by `firestore.test.js` against the Firestore Emulator.*

---

## 3. Detailed Suite Coverage Matrix

### A. `firestore.test.js` (16/16 PASSED) & `storage.test.js` (1/1 PASSED)
- Unauthenticated access blocked across all collections (default-deny).
- `/users/{uid}` owner isolation and privileged-field immutability (`isVerified`, `isProCreator`, `premiumTier`, `verifiedUtrNumber`, `role`, `isAdmin`).
- `/directory_profiles/{username}` PII field rejection (`email`, `phone`, `verifiedUtrNumber`), owner-only updates, and bounded `limit <= 25` anti-enumeration enforcement (Issue 2.5).
- `/shared_posts`, `/shared_stories`, `/shared_media` private-account privacy enforcement (non-follower denied, follower/owner/public allowed, forged `isPrivateAuthor = false` denied — Issue 2.1).
- Bidirectional blocking enforcement across reads (`shared_posts`, `shared_stories`, `shared_media`, `shared_visitors`) and writes (DMs, calls, comments, follows) with admin exemption (Issue 2.2).
- `/shared_posts` zero fake counters and atomic `/likes/{uid}`, `/saves/{uid}`, `/views/{uid}` subcollections.
- `/shared_stories` 24h expiration, `CLOSE_FRIENDS` allowlist, and atomic single-vote `/poll_votes/{uid}`.
- `/shared_comments` post existence, post-owner-only pinning, and atomic likes.
- `/conversations` & `/shared_messages` participant-only access, recipient-only request acceptance & seen receipts, edit/delete/anonymize rules.
- `/call_rooms` caller/callee SDP/ICE field isolation and terminal state immutability (`ENDED`, `DECLINED`, `REJECTED`, `BUSY`, `FAILED`).
- `/payment_transactions` zero-client-verify (`PENDING_SERVER_VERIFICATION` / `UNVERIFIED` / `FAILED` create only; client cannot mark `VERIFIED`; admin/server-only verification).
- `/follow_requests`, `/reports`, `/moderation_actions`, `/app_config/{docId}`, and `/admins/{uid}` admin-only boundaries.
- `storage.test.js`: `/stories/{userId}/**` default-DENY on missing metadata, mandatory `visibility` metadata on write, `PUBLIC` read, and `CLOSE_FRIENDS` allowlisted viewer isolation (Issue 2.3).

### B. `VibeoLocalDatabaseMigrationTest` (1/1 PASSED)
- Builds a realistic SQLite v1 database with pre-existing `cached_posts` and `cached_messages` rows.
- Runs `VibeoLocalDatabase.MIGRATION_1_2` (with idempotent `PRAGMA table_info` column guards).
- Verifies all pre-existing v1 rows survive intact, and verifies read/write operations on new v2 tables (`pending_offline_actions` and `creator_drafts`).

### C. `CallStateMachineTest` (6/6 PASSED)
- Legal outgoing and incoming call lifecycle transitions.
- ICE failure transition to terminal `FAILED` state and `VibeoWebRtcCallManager.isTurnConfigured()` detection (Issue 3.2).
- Strict blocking of illegal transitions and terminal state reopening.
- Wire status alias parsing and safe fallback on unknown strings.

### D. `PaymentMediaAndNotificationTest` (11/11 PASSED)
- Strict UPI VPA and 12-digit UTR format validation; `PaymentRepository.isPaymentBackendConfigured()` detection (Issue 3.1).
- Deterministic, collision-resistant idempotent payment transaction ID generation.
- Media MIME normalization, SHA-256 content hashing, and `MediaRepository.resolveStoryVisibility()` alignment with `storage.rules` (Issue 2.3).
- `UserProfile.moderationState` shadowban separation ensuring `premiumTier` stays within `['FREE', 'STANDARD', 'PREMIUM_MAX']` (Issue 5.2).
- Directory projection maps (`toDirectoryCreateMap` / `toDirectoryUpdateMap`) strip PII and server-owned entitlements.
- 24-hour story expiration (`STORY_LIFETIME_MS`) and highlight exemption.
- Notification lock-screen preview redaction, `VibeoDeepLink` intent round-trip, and `VibeoNotificationManager.handleRemoteNotificationPayload()` malformed-payload safety (Issue 3.3).
- PBKDF2-HMAC-SHA256 PIN hashing, blank-hash rejection, and brute-force lockout enforcement.

### E. `VibeoSecurityAndArchitectureTest` (10/10 PASSED)
- Firestore error handler PII scrubbing and non-throwing safe user messaging.
- Secret Space vault PIN rejection of empty / `0000` pins and exact-match unlock.
- Offline preview blocking of reserved admin handles.
- PBKDF2 hashing and lockout verification.
- Creator tip sheet disclosure of pending server verification and zero personal UPI leakage.
- Auth screen offline preview dialog PIN validation.
- UserProfile & Post serialization sanitization of privilege-escalation fields.
- Promo coupon rejection of invalid codes without silent fallback.
- `VibeoWebRtcCallManager.applyRemoteAnswer` safety without an active session.
- DM screen typing indicator, delivery status, and honest transport labels.

### F. `ExampleRobolectricTest` (33/33 PASSED) & `VibeoAiRecommendationTest` (5/5 PASSED)
- Full Compose UI journeys across Auth, Home Feed, Reels, Stories, Explore, Create Studio, Direct Messages, WebRTC Call Studio (voice/video switch, camera flip, PiP, audio route, hangup summary card), Profile isolation, Settings, Theme presets/OLED/Liquid Glass, AI For You ranking, Not Interested + Undo, AI Taste Reset, and Create Studio AI Smart Music Picks.

---

## 4. Recommended Manual Physical-Device QA (Pre-Production)
Because local JVM tests cannot exercise real camera hardware, cellular NATs, or Google Play Services:
1. Two-device WebRTC audio/video call across Wi-Fi <-> 4G/5G (requires live `TURN_CREDENTIAL_ENDPOINT`).
2. End-to-end UPI intent -> PSP settlement -> webhook verification -> Firestore entitlement sync (requires live `PAYMENT_VERIFICATION_URL` & `PLATFORM_MERCHANT_UPI_ID`).
3. Background & killed-app FCM push delivery and deep-link opening on Android 13, 14, and 15 (requires deployed Cloud Functions push worker).
4. In-app permanent Account Deletion followed by fresh sign-in verification.
