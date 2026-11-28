# Vibeo Max — Remediation Changelog (Phases A–I)

This changelog documents every stabilization, security hardening, modularization, testing, and documentation wave executed on Vibeo Max while preserving its Liquid Glass UI, OLED themes, animations, navigation, and complete feature set.

---

## Phase A — Baseline Audit
- Created `docs/engineering/BASELINE_AUDIT.md` cataloging architecture, critical security flaws (`C1`–`C12`), media/WebRTC resource hazards, god-class ViewModel couplings, Room schema risks, and missing safety/lifecycle paths.

## Phase B — Firebase Security Rules, Storage Rules & Blueprint Alignment
- **`firestore.rules`**:
  - Enforced strict default-deny (`allow read, write: if false`).
  - Added `isAdmin()` grounded strictly in Firebase Auth custom claim (`admin == true`) or server-managed `/admin_users/{uid}`.
  - Moved OTA release config to `/app_config/{docId}` (admin-only writes).
  - Isolated PII in `/users/{userId}` and stripped PII fields from `/directory_profiles/{username}`.
  - Added subcollection rules for `likes`, `saves`, `views`, `replies`, `fcm_tokens`, `blocked_users`, `restricted_users`, `notifications`, and `close_friends`.
  - Enforced 24h & Close Friends visibility on `/shared_stories`, post-owner pin control on `/shared_comments`, caller/callee field-isolated & terminal-locked `/call_rooms`, and zero-client-verify `/payment_transactions` (`PENDING_VERIFICATION` on create; server/admin-only verification).
  - Added `/follow_requests`, `/reports`, and `/moderation_actions` rules.
- **`storage.rules`**: Enforced authenticated reads, strict MIME/size allowlists, owner-only writes, and Close Friends / private DM isolation across `posts/`, `stories/`, `avatars/`, and `private_media/`.
- **`firebase-blueprint.json`**: Synced 1:1 with hardened Firestore collections and schemas.
- **`firestore.test.js`**: Verified **13/13 PASS (0 failed, 0 skipped)** against the local Firestore Emulator (`127.0.0.1:8085`) and deployed rules via `deploy_firebase`.

## Phase C — Core Models, Security Primitives & Room v2 Migration
- **`app/src/main/java/com/example/security/SecurityHelpers.kt`**:
  - Implemented `PinSecurityHelper` with PBKDF2-HMAC-SHA256 (100,000 iterations, random salt, constant-time compare) + progressive failed-attempt lockout.
  - Hardened `SecureSessionStore` & `SecurityHelpers` (`sanitizeId`, `getEncryptedPrefs` via `EncryptedSharedPreferences`).
- **`app/src/main/java/com/example/data/local/VibeoLocalDatabase.kt`**:
  - Upgraded Room schema v1 -> v2 with non-destructive `MIGRATION_1_2` (removed destructive fallback risk).
  - Added `PendingOfflineActionEntity` / `PendingOfflineActionDao` (durable offline outbox with retry backoff) and `CreatorDraftEntity` / `CreatorDraftDao` (persistent Create Studio drafts).
  - Added bounded cache eviction to prevent unbounded local SQLite growth.
- **`app/src/main/java/com/example/data/model/VibeoModels.kt`**:
  - Removed hardcoded personal UPI ID (`8269206563@fam`).
  - Added strict PII-free `toDirectoryCreateMap()` / `toDirectoryUpdateMap()`.
  - Extended `StoryItem` with `STORY_LIFETIME_MS` (24h), `expiresAtMs`, `visibility`, and `isHighlight`.
  - Extended `ChatMessageItem` with edit/delete/anonymization fields.
  - Added `FollowRequestItem`, `BlockedUserItem`, `SafetyReportItem`, and `CrossAccountDirectoryStore.markAccountDeletedLocally()`.

## Phase D — Hardened Repository Layer
- Eliminated all direct default-DB `Firebase.firestore` / `FirebaseFirestore.getInstance()` usages; standardized on the named Firestore database (`R.string.firestore_database_id`).
- Hardened & expanded 17 repositories under `com.example.data.repository`:
  - `PostRepository`, `StoryRepository`, `CommentRepository`, `FollowRepository`, `MessageRepository`, `CallRepository`, `MediaRepository`, `PaymentRepository`, `NotificationRepository`, `UserRepository`, `VibeoMaxRepository`.
  - Added `SafetyModerationRepository` (block/restrict/report/follow requests), `AccountDeletionRepository` (permanent profile/content/media/local cache cleanup + DM anonymization), and `FcmTokenRepository` (per-device token registration & pre-sign-out revocation).
- Enforced deterministic idempotent UPI transaction IDs, strict MIME/SHA-256 media validation, Storage rollback on Firestore write failure, and zero client-fabricated initial engagement counters.

## Phase E — WebRTC Calling, Media Playback & Notifications
- **`app/src/main/java/com/example/calling/CallStateMachine.kt`**: Formalized call states, legal transitions, terminal locks, wire parsing, and ringing/connecting/reconnecting timeout constants.
- **`app/src/main/java/com/example/calling/VibeoWebRtcCallManager.kt`**:
  - Removed synthetic sine-wave mic fallback in favor of real telemetry.
  - Added ephemeral TURN credential fetching via `BuildConfig.TURN_CREDENTIAL_ENDPOINT` with safe STUN fallback.
  - Wired `onCallStateChanged` callbacks, safe non-native JVM handling (`UNAVAILABLE` state), and full `scope.cancel()` / resource teardown in `release()`.
- **`app/src/main/java/com/example/ui/components/VibeoMusicEngine.kt`**:
  - Added `VibeoPlaybackCoordinator` for single-owner video playback across screens.
  - Upgraded `VibeoVideoPlayer` with `LifecycleEventObserver`, `VideoPlaybackState`, local & remote playback, and retry UI; removed fake progress timer.
- **`app/src/main/java/com/example/notifications/VibeoNotificationManager.kt`**:
  - Created 4 Android OS channels (`vibeo_messages`, `vibeo_calls`, `vibeo_social`, `vibeo_system`).
  - Added Android 13+ `POST_NOTIFICATIONS` permission check, lock-screen preview redaction (`notificationPreviewsEnabled`), and `VibeoDeepLink` intent builder/parser.

## Phase F — ViewModel Modularization & Lifecycle Wiring
- Extracted 3 domain coordinators under `com.example.ui.viewmodel.coordinators`:
  - `CallSessionCoordinator.kt`
  - `SafetyPrivacyCoordinator.kt`
  - `MediaPublishCoordinator.kt`
- Wired coordinators into `VibeoMaxViewModel.kt`:
  - Rule-aligned `listenToCloudStories()` via `storyRepository.observeStories()`.
  - Offloaded `refreshCrossAccountData()` to `Dispatchers.IO`.
  - Unified `publishFromCreateStudio` behind a single canonical publish lock with Storage upload + rollback and zero fake view/like counts.
  - Migrated OTA lookup to `/app_config/ota_release`.
  - Redirected Gift Stars to verified UPI tips; removed client-side `isVerified = true` self-activation.
  - Switched caption edits & pinning to targeted Firestore `update()`.
  - Ensured complete cleanup in `onCleared()`.

## Phase G — UI, Safety Controls, Monetization, Accessibility & BuildConfig
- **`MainActivity.kt`**: Initialized notification channels, handled `onCreate`/`onNewIntent` deep links, added Android 13+ `POST_NOTIFICATIONS` runtime permission launcher, and adopted `collectAsStateWithLifecycle()`.
- **`AndroidManifest.xml`**: Added `android.permission.POST_NOTIFICATIONS`.
- **`AuthScreen.kt`**: Revokes device FCM token prior to `Firebase.auth.signOut()`; increased Close `IconButton` to `48.dp`.
- **`GlobalModalsAndSheets.kt`**: Wired Report reason picker, Block, and Restrict into `PostOptionsBottomSheet`; removed personal UPI ID; increased Remove Song `IconButton` to `48.dp`.
- **`InstagramSettingsScreen.kt` & `NavGraph.kt`**: Wired Notification Previews toggle, incoming Follow Requests Accept/Decline, Blocked Accounts list + Unblock, and permanent Delete Account dialog with `DELETE` confirmation and live `AccountDeletionUiState`.
- **`UpiCreatorTipSheet.kt` & `ExclusiveFeaturesModals.kt`**: Replaced personal UPI ID with `BuildConfig.PLATFORM_MERCHANT_UPI_ID` / `PLATFORM_MERCHANT_NAME`, disabled checkout when merchant is unconfigured, and forwarded coupon codes to backend without client-side price reductions.
- **`ExploreAndCreateStudioScreen.kt`**: Removed artificial `coerceAtLeast(120L)` view count floor.
- **`app/build.gradle.kts` & `.env.example`**: Added safe escaped `buildConfigField` declarations for non-secret public endpoints/merchant config (`System.getenv(...)`) while keeping `.env.example` commented to avoid breaking Java compilation or APK sharing, and preserving all `signingConfigs` & `buildTypes`.

## Phase H — Automated Test Suite Expansion & Rules Deployment
- Hardened `FirestoreEmulatorTestBase.kt` to verify both Firestore (`8085`) and Auth (`9099`) emulator ports before executing JVM emulator tests.
- Added 3 new test suites:
  - `CallStateMachineTest.kt`
  - `VibeoLocalDatabaseMigrationTest.kt`
  - `PaymentMediaAndNotificationTest.kt`
- Updated legacy test assertions in `ExampleRobolectricTest.kt` and `VibeoSecurityAndArchitectureTest.kt` to match zero-trust merchant checkout behavior (no personal UPI ID).
- Deployed verified `firestore.rules` via `deploy_firebase`.

## Phase I — Engineering Documentation Suite
- Completed all 7 engineering documents under `docs/engineering/`:
  `BASELINE_AUDIT.md`, `SECURITY_AUDIT.md`, `ARCHITECTURE.md`, `TEST_PLAN.md`, `EXTERNAL_SERVICES.md`, `RELEASE_CHECKLIST.md`, and `CHANGELOG_REMEDIATION.md`.
