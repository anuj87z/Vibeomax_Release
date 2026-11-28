# Vibeo Max — Architecture & Engineering Reference

## 1. Architectural Pattern & Layer Boundaries

Vibeo Max follows an **MVVM + Repository + Domain Coordinator** architecture built on Kotlin, Jetpack Compose (Material 3 + Liquid Glass design system), StateFlow, Kotlin Coroutines, Room (local durable cache & outbox), and Firebase (Authentication, Cloud Firestore named database, Cloud Storage, App Check, Firebase AI Logic).

```
┌──────────────────────────────────────────────────────────────────────┐
│  UI Layer (Jetpack Compose + Material 3 + Liquid Glass)              │
│  MainActivity -> NavGraph -> Screens & BottomSheets                  │
│  • Lifecycle-safe StateFlow collection (collectAsStateWithLifecycle) │
│  • Edge-to-Edge WindowInsets, 48dp min touch targets, testTags       │
└──────────────────────────────────┬───────────────────────────────────┘
                                   │ StateFlow / Event callbacks
┌──────────────────────────────────▼───────────────────────────────────┐
│  Presentation & Coordination Layer                                   │
│  VibeoMaxViewModel                                                   │
│   ├── CallSessionCoordinator      (WebRTC FSM, single-attach, busy)  │
│   ├── SafetyPrivacyCoordinator    (block/restrict/report/deletion)   │
│   └── MediaPublishCoordinator     (atomic publish lock + rollback)   │
└──────────────────────────────────┬───────────────────────────────────┘
                                   │ Suspend / Flow APIs
┌──────────────────────────────────▼───────────────────────────────────┐
│  Domain & Platform Engines                                           │
│  • CallStateMachine & VibeoWebRtcCallManager (WebRTC PeerConnection) │
│  • VibeoPlaybackCoordinator & VibeoVideoPlayer (single-owner media)  │
│  • VibeoNotificationManager (4 OS channels, redaction, deep links)   │
│  • VibeoAiRecommendationEngine & VibeoGeminiAiService                │
│  • SecurityHelpers & PinSecurityHelper (PBKDF2 + EncryptedPrefs)     │
└──────────────────────────────────┬───────────────────────────────────┘
                                   │
┌──────────────────────────────────▼───────────────────────────────────┐
│  Data & Repository Layer (17 Focused Repositories)                   │
│  AuthRepository · UserRepository · PostRepository · ReelsRepository  │
│  StoryRepository · CommentRepository · FollowRepository              │
│  MessageRepository · CallRepository · MediaRepository                │
│  PaymentRepository · NotificationRepository · FcmTokenRepository     │
│  SafetyModerationRepository · AccountDeletionRepository              │
│  SettingsRepository · VibeoMaxRepository (facade/workspace sync)     │
└─────────────────┬────────────────────────────────┬───────────────────┘
                  │                                │
┌─────────────────▼──────────────┐  ┌──────────────▼───────────────────┐
│  Local Persistence (Room v2)   │  │  Firebase Cloud Backend          │
│  VibeoLocalDatabase            │  │  • Firestore (named database)    │
│  • CachedPostEntity            │  │  • Firebase Auth (Google)        │
│  • CachedMessageEntity         │  │  • Firebase Storage (strict MIME)│
│  • PendingOfflineActionEntity  │  │  • Firebase App Check            │
│  • CreatorDraftEntity          │  │  • Firebase AI Logic (Gemini)    │
│  • Non-destructive MIGRATION_1_2│  └─────────────────────────────────┘
└────────────────────────────────┘
```

---

## 2. ViewModel Modularization (Coordinator Extraction)

To prevent god-class growth in `VibeoMaxViewModel` while keeping all existing screen bindings intact without breaking navigation or UI state, three high-risk domains were decomposed into dedicated coordinators under `com.example.ui.viewmodel.coordinators`:

| Coordinator | File | Responsibilities |
|---|---|---|
| `CallSessionCoordinator` | `ui/viewmodel/coordinators/CallSessionCoordinator.kt` | Enforces `CallStateMachine` transitions, prevents illegal state jumps or re-entry after terminal states (`ENDED`, `REJECTED`, `BUSY`, `FAILED`), deduplicates active `call_rooms` Firestore listeners (single-attach guard), auto-rejects concurrent incoming calls with `BUSY`, and runs ringing (`30s`), connecting (`20s`), and reconnecting (`15s`) timeout watchdogs. |
| `SafetyPrivacyCoordinator` | `ui/viewmodel/coordinators/SafetyPrivacyCoordinator.kt` | Manages user blocking, restricting, unblocking, abuse reporting (`reports` collection), incoming follow request acceptance/decline (`follow_requests`), and orchestrated permanent account deletion with explicit `AccountDeletionUiState` feedback. |
| `MediaPublishCoordinator` | `ui/viewmodel/coordinators/MediaPublishCoordinator.kt` | Provides a concurrency-safe single canonical publishing lock (`isPublishing`), validates local media URIs (MIME/size/SHA-256), uploads to Firebase Storage with rollback cleanup if the Firestore write fails, and enforces zero client-fabricated initial engagement counters. |

---

## 3. Data Layer & Named Firestore Database

All Firestore repositories resolve the configured named database via `R.string.firestore_database_id` (`ai-studio-android-vibeomax-6602c85d-cb12-47d7-8eaf-bd77c85fa66c`) — zero direct `Firebase.firestore` default-DB shortcuts remain in production code.

### Canonical Firestore Collections
- `/users/{userId}` — Private user profile & workspace state (owner-only read/write, admin read).
  - `/users/{userId}/fcm_tokens/{deviceId}` — Per-device push notification tokens (owner-only CRUD).
  - `/users/{userId}/blocked_users/{targetUid}` — Blocked user records (owner-only CRUD).
  - `/users/{userId}/restricted_users/{targetUid}` — Restricted user records (owner-only CRUD).
  - `/users/{userId}/notifications/{notifId}` — User activity inbox.
  - `/users/{userId}/close_friends/{friendUid}` — Close Friends list for private story visibility.
- `/directory_profiles/{username}` — Public discovery directory with **PII stripped** (no email, phone, wallet/UPI ID, or private preferences) via `toDirectoryCreateMap()` / `toDirectoryUpdateMap()`.
- `/shared_posts/{postId}` — Canonical posts & reels with subcollections `/likes/{uid}` and `/saves/{uid}` for atomic per-user engagement.
- `/shared_stories/{storyId}` — 24-hour expiring stories (`expiresAtMs`, `visibility` = `PUBLIC` | `CLOSE_FRIENDS`, `isHighlight`) with `/views/{uid}` and `/replies/{replyId}` subcollections.
- `/shared_comments/{commentId}` — Comments & replies with post-owner pin control and `/likes/{uid}` subcollection.
- `/conversations/{threadId}` & `/shared_messages/{messageId}` — Canonical sorted DM threads, message requests, edit/delete/anonymize metadata, reactions, and read receipts.
- `/call_rooms/{callId}` — WebRTC SDP offer/answer and ICE candidate signaling with caller/callee field isolation and terminal status lock.
- `/follow_requests/{requestId}` — Private-account follow approval queue.
- `/payment_transactions/{txId}` — Zero-trust payment ledger (`PENDING_SERVER_VERIFICATION` or `UNVERIFIED` created by client; only `/admins/{uid}` / Admin SDK may transition to `VERIFIED`, `FAILED`, or `REFUNDED`).
- `/reports/{reportId}` & `/moderation_actions/{actionId}` — Trust & Safety reporting and admin moderation audit trail.
- `/app_config/{docId}` — Publicly readable app/OTA release metadata writable only by admins (migrated out of the public directory namespace).
- `/admins/{uid}` — Server/Console-managed admin registry (read-only to owner/admins; zero client writes).

---

## 4. Local Persistence & Offline Outbox (Room v2)

`VibeoLocalDatabase` (`com.example.data.local.VibeoLocalDatabase`) was upgraded from schema version `1` to version `2` with an explicit non-destructive `MIGRATION_1_2` (no `fallbackToDestructiveMigration()`):

1. `cached_posts` (existing v1 table, preserved across upgrade; bounded eviction keeps the most recent cache entries).
2. `cached_messages` (existing v1 table, preserved across upgrade).
3. `pending_offline_actions` (new in v2): Durable offline outbox storing `actionId`, `actionType` (`SEND_MESSAGE`, `TOGGLE_LIKE`, `TOGGLE_SAVE`, `FOLLOW_USER`, `EDIT_MESSAGE`, `DELETE_MESSAGE`), `payloadJson`, `status` (`PENDING`, `IN_FLIGHT`, `FAILED`), `retryCount`, `lastError`, `createdAtMs`, and `nextAttemptAtMs` for deterministic retry backoff.
4. `creator_drafts` (new in v2): Local persistence for Create Studio media, caption, filter/adjustment parameters, music selection, polls, and collaborator tags so creator work survives process death.

---

## 5. Media, Playback & WebRTC Lifecycle

- **Video Playback (`VibeoPlaybackCoordinator` + `VibeoVideoPlayer`)**: Enforces a single active video owner across Feed, Reels, Stories, and DM media previews. Automatically pauses previous owners on scroll/tab switch, listens to `LifecycleEventObserver` (`ON_PAUSE` / `ON_STOP` / `ON_DESTROY`), renders real local and remote video playback states (`IDLE`, `BUFFERING`, `PLAYING`, `PAUSED`, `ERROR` with retry), and eliminated synthetic progress timers.
- **WebRTC Calling (`CallStateMachine` + `VibeoWebRtcCallManager` + `CallSessionCoordinator`)**:
  - Formal states: `IDLE`, `OUTGOING_RINGING`, `INCOMING_RINGING`, `CONNECTING`, `CONNECTED`, `RECONNECTING`, `ENDED`, `REJECTED`, `BUSY`, `FAILED`.
  - Real `AudioRecord`/`PeerConnection` mic telemetry (fake sine-wave fallback removed).
  - Dynamic ephemeral TURN credential fetching when `BuildConfig.TURN_CREDENTIAL_ENDPOINT` is configured, gracefully falling back to STUN-only when unconfigured.
  - Full teardown in `VibeoWebRtcCallManager.release()` (`PeerConnection`, `CameraVideoCapturer`, `SurfaceTextureHelper`, `EglBase`, audio focus restoration, ringtone/ringback stop, and `scope.cancel()`).
  - Non-native JVM runtimes (such as Robolectric) cleanly transition `_iceState` to `UNAVAILABLE` without crashing or breaking UI tests, while real Android ICE failures (`PeerConnection.IceConnectionState.FAILED`) invoke `CallState.FAILED` cleanup.

---

## 6. Notifications & Deep Linking

`VibeoNotificationManager` registers four Android notification channels on app startup (`MainActivity.onCreate`):
- `vibeo_messages` (High importance)
- `vibeo_message_requests` (Default importance)
- `vibeo_calls` (High importance)
- `vibeo_social` (Default importance)

Key safeguards:
- Checks `POST_NOTIFICATIONS` on Android 13+ (API 33+) and requests permission cleanly via `ActivityResultContracts.RequestPermission`.
- Honors user privacy preference (`showNotificationPreviews`): when disabled, message body previews are redacted to generic notifications (`"You have a new direct message"`).
- `VibeoDeepLink` parses `onCreate` and `onNewIntent` payloads (`CHAT`, `CALL`, `POST`, `PROFILE`, `NOTIFICATIONS`) and `handleRemoteNotificationPayload` safely ignores malformed payloads.
- `FcmTokenRepository` registers per-device tokens under `/users/{uid}/fcm_tokens/{deviceId}` on sign-in and explicitly removes the token before `Firebase.auth.signOut()`.

---

## 7. Security & Cryptography Architecture

- **Admin / Privacy PINs**: `PinSecurityHelper` (`com.example.security.SecurityHelpers`) hashes PINs with **PBKDF2WithHmacSHA256** (100,000 iterations, 16-byte random salt, constant-time verification) and enforces exponential lockout after repeated failed attempts.
- **Encrypted Local Storage**: `SecureSessionStore` & `SecurityHelpers.getEncryptedPrefs()` wrap AndroidX `EncryptedSharedPreferences` (AES-256-SIV key encryption + AES-256-GCM value encryption) backed by Android Keystore `MasterKey`.
- **Zero-Trust Monetization**: No hardcoded personal UPI IDs remain in code or tests; merchant configuration is injected via `BuildConfig.PLATFORM_MERCHANT_UPI_ID` / `PLATFORM_MERCHANT_NAME`. Checkout is disabled when unconfigured, coupons are forwarded verbatim to the backend without client-side price reductions, and payment entitlements are never self-activated on the client.
