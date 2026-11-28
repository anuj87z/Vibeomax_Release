# Vibeo Max — Phase 0 Baseline Engineering Audit

**Date:** 2026-11-18  
**Audit Mode:** Read-Only Baseline Inspection (Zero Application Code Changes Performed)  
**Target Platform:** Android (Kotlin, Jetpack Compose, Material 3, Firebase Auth, Cloud Firestore, Firebase Storage, Room, WebRTC)  
**Firestore Named Database ID:** `ai-studio-android-vibeomax-6602c85d-cb12-47d7-8eaf-bd77c85fa66c`

---

## 1. Project Inventory & Architecture Baseline

| Layer | Key Files | Lines (approx.) | Current State |
| :--- | :--- | :---: | :--- |
| **App Entry & Navigation** | `MainActivity.kt`, `ui/navigation/NavGraph.kt` | 285 / 880 | Edge-to-edge enabled; `collectAsState()` instead of `collectAsStateWithLifecycle()`; missing `POST_NOTIFICATIONS` / deep link routing |
| **ViewModel Layer** | `ui/viewmodel/VibeoMaxViewModel.kt` | **4,302** | Monolithic god-class mixing feed, reels, stories, DMs, WebRTC, payments, OTA, moderation, AI taste, and raw Firestore listeners |
| **Repositories** | `AuthRepository`, `UserRepository`, `PostRepository`, `ReelsRepository`, `StoryRepository`, `CommentRepository`, `FollowRepository`, `MessageRepository`, `CallRepository`, `MediaRepository`, `PaymentRepository`, `NotificationRepository`, `SettingsRepository`, `VibeoMaxRepository` | ~4,600 total | Redundant dual paths (`VibeoMaxRepository` + individual repositories) causing duplicate Firestore writes and inconsistent rules |
| **Security & App Check** | `firestore.rules`, `storage.rules`, `SecurityHelpers.kt`, `AppCheckInitializer.kt` | 962 / 43 / 195 / 74 | Critical gaps in counters, DM participants, call field isolation, stories, blocks/reports, and payment fields |
| **Local Persistence** | `data/local/VibeoLocalDatabase.kt` | 375 | Room v1 with `fallbackToDestructiveMigrationOnDowngrade(true)`, no offline retry outbox, dropped fields on cached entities |
| **WebRTC Calling** | `calling/VibeoWebRtcCallManager.kt`, `CallRepository.kt` | 702 / 290 | Missing formal state machine, missing ringing/ICE timeouts, duplicate listener attach, synthetic mic wave fallback, STUN-only without TURN backend |
| **Media & Playback** | `ui/components/VibeoMusicEngine.kt`, `InstagramImageProcessor.kt` | 3,359 | Single audio owner exists, but video player lacks single-player coordination, HTTPS streaming resilience, and Data Saver gating |
| **UI Screens** | `HomeAndStoriesScreen.kt`, `CreateStudioScreen.kt`, `DirectMessagesAndCallScreen.kt`, `InstagramSettingsScreen.kt`, `GlobalModalsAndSheets.kt`, `ExclusiveFeaturesModals.kt`, `UpiCreatorTipSheet.kt`, `AuthScreen.kt`, etc. | ~26,000+ | Liquid Glass UI & OLED theme intact; must be preserved without redesign while hardening logic, accessibility, and IME/lifecycle safety |
| **Tests** | `firestore.test.js`, `VibeoMaxRepositoryRuleTest.kt`, unit/Robolectric tests | 383+ | Only 8 JS rule tests; `VibeoMaxRepositoryRuleTest.kt` fails offline when local Auth/Firestore emulators aren't running |

---

## 2. Verified Findings Register

### CRITICAL SEVERITY FINDINGS

#### [CRIT-01] Arbitrary Client Counter & Engagement List Forgery on `shared_posts`
- **Severity:** `CRITICAL`
- **File Paths:** `/firestore.rules` (lines 437–451), `/app/src/main/java/com/example/data/repository/VibeoMaxRepository.kt` (lines 389–417), `/app/src/main/java/com/example/ui/viewmodel/VibeoMaxViewModel.kt` (lines 2713, 3827–3828)
- **Evidence:**
  - `firestore.rules:444–450` permits any signed-in user to mutate `likesCount`, `likedByUserIds`, `isLiked`, `savedByUserIds`, `isSaved`, `commentsCount`, `viewsCount`, `giftStarsCount`, `isFollowingCreator`, `isFavoriteCreator` on any other user's post with no delta constraint (`+1/-1`), no subcollection ownership check, and no payment verification.
  - `VibeoMaxViewModel.kt:3827–3828` initializes newly published posts with random fake views `viewsCount = (520L..890L).random()` and `guaranteedReachTarget = (650..980).random()`.
  - `VibeoMaxViewModel.kt:2713` mutates `giftStarsCount + 10L` directly from the client without a verified transaction.
- **Root Cause:** Engagement state was modeled as mutable arrays/booleans/counters directly on the parent post document without per-user interaction subcollections or strict rule delta bounds.
- **Impact:** Any authenticated attacker can set any post's `likesCount`, `viewsCount`, or `giftStarsCount` to arbitrary numbers, erase all other users from `likedByUserIds`/`savedByUserIds`, corrupt shared `isLiked`/`isSaved` booleans globally, and forge creator earnings metrics.
- **Proposed Solution:**
  1. Introduce per-user engagement subcollections (`/shared_posts/{postId}/likes/{uid}`, `/shared_posts/{postId}/saves/{uid}`, `/shared_posts/{postId}/views/{uid}`) strictly owned by `request.auth.uid == uid`.
  2. Restrict non-owner updates on `/shared_posts/{postId}` to single-step counter deltas (`+/- 1` for likes/comments, `+1` for views) and disallow non-owners from mutating `giftStarsCount`, `isLiked`, `isSaved`, `isFollowingCreator`, `isFavoriteCreator`, or wiping engagement lists.
  3. Initialize new posts with `viewsCount = 0L`, `likesCount = 0L`, `commentsCount = 0L`, `giftStarsCount = 0L` (remove fake random initial views).
- **Verification Plan:** Add adversarial tests in `firestore.test.js` proving arbitrary counter jumps, list wipes, duplicate likes, and client `giftStarsCount` forgery are rejected with `PERMISSION_DENIED`, while valid atomic like/unlike/save/unsave/view batches succeed.

#### [CRIT-02] Unrestricted Counter, Poll, and Pin Manipulation on `shared_stories` & `shared_comments`
- **Severity:** `CRITICAL`
- **File Paths:** `/firestore.rules` (lines 467–480, 496–507), `/app/src/main/java/com/example/data/repository/StoryRepository.kt`, `/app/src/main/java/com/example/data/repository/CommentRepository.kt`
- **Evidence:**
  - `firestore.rules:478` allows any signed-in user to arbitrarily overwrite `isSeen`, `isLiked`, `pollVotesA`, `pollVotesB`, `votedOption`, `totalGiftStars` on any story.
  - `firestore.rules:506` allows any signed-in user (not even the post owner!) to overwrite `isPinned` and `likesCount` on any comment on any post.
- **Root Cause:** Shared per-viewer booleans and unconstrained integer counters were left open in non-owner update branches.
- **Impact:** Any user can stuff story polls to millions of votes, mark a story seen/unseen for everyone, forge `totalGiftStars`, and pin/unpin or inflate likes on arbitrary comments on other creators' posts.
- **Proposed Solution:**
  1. Add `/shared_stories/{storyId}/views/{uid}`, `/shared_stories/{storyId}/likes/{uid}`, `/shared_stories/{storyId}/poll_votes/{uid}` and `/shared_comments/{commentId}/likes/{uid}` with `request.auth.uid == uid` ownership.
  2. Enforce `+1` single-step delta on `pollVotesA`/`pollVotesB` tied to `existsAfter(.../poll_votes/$(request.auth.uid))`, disallow non-owner `totalGiftStars` mutation, and restrict comment `isPinned` strictly to the post owner or admin.
- **Verification Plan:** Emulator rules tests verifying poll ballot-stuffing, unauthorized comment pinning, and arbitrary comment like inflation fail with `PERMISSION_DENIED`.

#### [CRIT-03] DM Participant List Forgery, Missing Canonical Conversation Gate, & Forged Read Receipts
- **Severity:** `CRITICAL`
- **File Paths:** `/firestore.rules` (lines 528–604), `/app/src/main/java/com/example/data/repository/MessageRepository.kt` (lines 127–209), `/app/src/main/java/com/example/ui/viewmodel/VibeoMaxViewModel.kt`
- **Evidence:**
  - `firestore.rules:546–555` (`shared_messages` `create`) trusts client-supplied `incoming().participantUids` without verifying canonical membership in `/conversations/{threadId}` or checking whether the recipient blocked the sender.
  - `firestore.rules:573` (`shared_messages` `update`) allows ANY participant — including the sender themselves — to set `isSeen = true` and `deliveryState = 'SEEN'` on their own message.
  - `firestore.rules:595–601` (`conversations` `update`/`delete`) allows mutating `participantUids` to add/remove arbitrary third parties as long as `request.auth.uid` stays in both lists, and allows a single participant to permanently `delete` the shared conversation document.
  - Message Requests are not separated/enforced at the conversation layer for non-followers or private accounts.
- **Root Cause:** Missing Parent Gate (`get()` on canonical `conversations/{threadId}`), missing immutability check on `participantUids`, and missing sender-vs-recipient role split on delivery/read receipts.
- **Impact:** Attackers can inject spoofed messages into any thread, add victims to threads, wipe shared conversation metadata, bypass blocks, and forge delivery/read states.
- **Proposed Solution:**
  1. Enforce canonical deterministic thread IDs (`uidA_uidB` sorted) and `conversations/{threadId}` creation/membership checks before or alongside `shared_messages` writes.
  2. Lock `participantUids` as immutable on `conversations` update (`incoming().participantUids == existing().participantUids`), forbid destructive `delete` by a single participant (use per-user hide/archive instead), and enforce `status in ['REQUEST', 'ACCEPTED', 'ARCHIVED']`.
  3. On `shared_messages` update: only the **non-sender** participant (`request.auth.uid != existing().senderUid`) can mark `isSeen = true` or `deliveryState in ['DELIVERED', 'SEEN']`; only the sender can edit text or soft-delete (`isDeleted = true`) within message bounds.
  4. Enforce block checks (`!exists(/databases/$(database)/documents/users/$(recipientUid)/blocked_users/$(request.auth.uid))`) on message/conversation creation.
- **Verification Plan:** Emulator rules tests verifying forged `participantUids`, cross-thread injection, sender-forged `isSeen`, blocked-user DM send, and unauthorized conversation deletion all fail.

#### [CRIT-04] WebRTC Call Signaling Missing Caller/Callee Isolation, State Machine, Timeouts, & Duplicate Listeners
- **Severity:** `CRITICAL`
- **File Paths:** `/firestore.rules` (lines 673–712), `/app/src/main/java/com/example/data/repository/CallRepository.kt`, `/app/src/main/java/com/example/calling/VibeoWebRtcCallManager.kt`, `/app/src/main/java/com/example/ui/viewmodel/VibeoMaxViewModel.kt` (lines 3455–3620)
- **Evidence:**
  - `firestore.rules:695–704` lets either participant overwrite `offerSdp`, `answerSdp`, `callerCandidates`, `calleeCandidates`, and `status` with any string in the enum (even transitioning `ENDED -> CONNECTED`).
  - `VibeoMaxViewModel.kt:3462` and `3467` call `attachActiveCallRoomListener(room.id)` twice in `startCallSimulator`, creating duplicate snapshot listeners and SDP/ICE race conditions.
  - `CallRepository.publishAnswerSdp` immediately writes `status = "CONNECTED"` before ICE/DTLS actually connects.
  - No ringing timeout (calls stay `RINGING` indefinitely), no ICE connection timeout, no `BUSY` state when already in a call.
  - `VibeoWebRtcCallManager.kt:621` generates a synthetic sine-wave audio level when real WebRTC stats aren't present, and `scope` is never cancelled in `release()`.
- **Root Cause:** Simplified prototype signaling without role-split Firestore rules, formal state machine transitions, or call timeout timers.
- **Impact:** Call hijacking/poisoning via swapped SDP/ICE writes, stuck calls, ghost audio, leaked coroutines/PeerConnections, and broken real-world call reliability.
- **Proposed Solution:**
  1. Partition `call_rooms` Firestore rules strictly: `callerUid` may update only `offerSdp`, `callerCandidates`, `status`, `endedAt`, `updatedAt`; `calleeUid` may update only `answerSdp`, `calleeCandidates`, `status`, `connectedAt`, `endedAt`, `updatedAt`; lock terminal states (`ENDED`, `REJECTED`, `DECLINED`, `BUSY`, `FAILED`) from transitioning back to active states; enforce block checks on call creation.
  2. Implement `CallState` (`IDLE`, `OUTGOING_RINGING`, `INCOMING_RINGING`, `CONNECTING`, `CONNECTED`, `RECONNECTING`, `REJECTED`, `BUSY`, `FAILED`, `ENDED`) + `CallStateMachine` transition validator.
  3. Add 45s ringing timeout, 20s connecting timeout, automatic `BUSY` rejection for concurrent incoming calls, single-attach listener guard, removal of synthetic mic wave, proper `scope.cancel()` on teardown, and documented TURN credential endpoint requirement.
- **Verification Plan:** Emulator rules tests for caller/callee field isolation and terminal state locking + JVM unit tests for `CallStateMachine` transitions and timeout handling.

#### [CRIT-05] Story Expiration (24h) & Close Friends Privacy Not Enforced in Backend Rules or Models
- **Severity:** `CRITICAL`
- **File Paths:** `/firestore.rules` (lines 459–465), `/app/src/main/java/com/example/data/repository/StoryRepository.kt`, `/app/src/main/java/com/example/data/model/VibeoModels.kt`
- **Evidence:**
  - `firestore.rules:460` sets `allow get, list: if true;` on `/shared_stories/{storyId}` with zero authentication, zero `expiresAt` check, and zero `isCloseFriends` enforcement.
  - `StoryItem` and `StoryRepository` do not persist `expiresAt` or `closeFriendsUids` on story documents.
- **Root Cause:** Close Friends was implemented purely as a visual green ring badge on the client, and story expiry was omitted from the schema.
- **Impact:** Private Close Friends stories are publicly readable by any unauthenticated or non-close-friend user, and expired stories persist forever in Firestore and UI feeds.
- **Proposed Solution:**
  1. Add `expiresAt` (Firestore `Timestamp`, `createdAt + 24h`), `isHighlight` (`Boolean`), and `allowedViewerUids` (`List<String>`, bounded `<= 100`) to `StoryItem` / `StoryRepository`.
  2. Enforce in `firestore.rules`: require `isSignedIn()`; if `existing().isCloseFriends == true`, allow read ONLY to owner (`existing().userId == request.auth.uid`), admin, or `request.auth.uid in existing().allowedViewerUids`; disallow non-owner reads of expired non-highlight stories (`existing().expiresAt > request.time || existing().isHighlight == true`).
  3. Filter expired stories client-side as well while keeping Highlights separate.
- **Verification Plan:** Emulator rules tests proving non-close-friend reads of Close Friends stories and reads of expired stories fail with `PERMISSION_DENIED`.

#### [CRIT-06] Unauthenticated Public Data Exposure & Storage Rules Gaps
- **Severity:** `CRITICAL`
- **File Paths:** `/firestore.rules` (lines 403, 430, 460, 489, 516, 652), `/storage.rules` (lines 1–43)
- **Evidence:**
  - `firestore.rules` allows `allow get, list: if true;` (unauthenticated!) on `directory_profiles` (which contains `creatorUpiId`, `districtOrTehsil`, `verifiedUtrNumber`), `shared_posts`, `shared_stories`, `shared_comments`, `shared_follows`, and `shared_media` (non-private).
  - `storage.rules:11,22,36` permits broad `image/.*` (which includes `image/svg+xml`), and `private_media` checks only a single `recipientUid` metadata string.
- **Root Cause:** Legacy open-read rules remained from early demo prototyping.
- **Impact:** Unauthenticated scraping of user directories, payment identifiers (`creatorUpiId`, `verifiedUtrNumber`), social graphs, and SVG/script upload vectors in Storage.
- **Proposed Solution:**
  1. Require `isSignedIn()` for social collections (`directory_profiles`, `shared_posts`, `shared_stories`, `shared_comments`, `shared_follows`, `shared_media`). Strip sensitive private fields (`verifiedUtrNumber`) from public `directory_profiles` (keep verification receipts inside owner-only `users/{uid}` and `payment_transactions`).
  2. Tighten `storage.rules` to explicit safe MIME allowlists (`image/jpeg`, `image/png`, `image/webp`, `video/mp4`, `video/quicktime`, `audio/mp4`, `audio/mpeg`, `audio/aac`, `audio/ogg`, `audio/webm`) and support `allowedUids` / `recipientUid` verification on private media.
- **Verification Plan:** Emulator rules tests verifying unauthenticated reads fail across all collections and verified rules deploy cleanly.

#### [CRIT-07] Missing Real Block, Restrict, Report & Moderation System
- **Severity:** `CRITICAL`
- **File Paths:** `/firestore.rules`, `/app/src/main/java/com/example/ui/screens/GlobalModalsAndSheets.kt` (line 999), `/app/src/main/java/com/example/ui/viewmodel/VibeoMaxViewModel.kt`
- **Evidence:**
  - Zero Firestore collections or rules exist for `reports`, `blocked_users`, `restricted_users`, or `moderation_actions`.
  - Tapping "Report Post" only shows a toast/local message without writing an auditable report record, rate-limiting, or enabling moderation.
  - Blocking a user is not enforced in Firestore rules for DMs, calls, follows, or comments, nor filtered across feeds.
- **Root Cause:** Trust & Safety features were left as UI placeholders.
- **Impact:** Fails Google Play UGC safety requirements; harassed users cannot block abusers from messaging/calling/commenting, and moderators have no report trail.
- **Proposed Solution:**
  1. Add Firestore collections & strict rules for `reports/{reportId}`, `users/{userId}/blocked_users/{targetUid}`, `users/{userId}/restricted_users/{targetUid}`, and `moderation_actions/{actionId}` (admin-only write).
  2. Build `SafetyModerationRepository` with structured report submission (reason, targetType, targetId, targetUid, details, client cooldown/deduplication), block/unblock, restrict/unrestrict, and real-time blocked/restricted UID observation.
  3. Wire block/restrict/report cleanly into `PostOptionsBottomSheet`, profile options, DM screen, Settings ("Blocked & Restricted Accounts"), and feed/comment/DM/call filters.
- **Verification Plan:** Rules tests for report creation, cross-user block-list isolation, blocked DM/call rejection, and unit tests for moderation filtering.

#### [CRIT-08] Missing Real Account Deletion Flow
- **Severity:** `CRITICAL`
- **File Paths:** `/app/src/main/java/com/example/ui/screens/InstagramSettingsScreen.kt`, `/app/src/main/java/com/example/data/repository/UserRepository.kt`, `/app/src/main/java/com/example/ui/viewmodel/VibeoMaxViewModel.kt`
- **Evidence:**
  - Settings screen has Sign Out and Privacy toggles, but zero Account Deletion entry point or implementation.
- **Root Cause:** Account lifecycle deletion was not built.
- **Impact:** Violates Google Play Account Deletion policy and user privacy expectations.
- **Proposed Solution:**
  1. Build `AccountDeletionRepository` implementing the user-approved policy: delete user's owned `shared_posts`, `shared_stories`, `shared_comments`, `shared_follows`, `follow_requests`, `users/{uid}/fcm_tokens`, `users/{uid}/blocked_users`, `users/{uid}/restricted_users`, `users/{uid}/posts`, `users/{uid}/stories`, `users/{uid}/notifications`, owned Storage media under `posts/{uid}/`, `stories/{uid}/`, `avatars/{uid}/`, `directory_profiles/{username}`, and `users/{uid}`; anonymize sent `shared_messages` (`senderName = "Deleted User"`, `senderUsername = "deleted_user"`, `text = "Message from deleted account"` where permitted); clear local Room cache and `EncryptedSharedPreferences`; delete Firebase Auth account (`currentUser.delete()`).
  2. Surface explicit re-authentication error truthfully when `FirebaseAuthRecentLoginRequiredException` occurs — never display fake deletion success.
  3. Add confirmation dialog ("Delete Account") in `InstagramSettingsScreen`.
- **Verification Plan:** Unit/Robolectric tests for deletion workflow error propagation + Firestore rules verification for owner deletion and sender message anonymization.

#### [CRIT-09] Payment Security Flaws: Schema Mismatch, Hardcoded Personal UPI Fallback, Client Coupon Math, & Client Privilege Trust
- **Severity:** `CRITICAL`
- **File Paths:** `/app/src/main/java/com/example/data/repository/PaymentRepository.kt` (lines 130–160), `/firestore.rules` (lines 380–396), `/app/src/main/java/com/example/ui/screens/ExclusiveFeaturesModals.kt` (lines 275, 340–392), `/app/src/main/java/com/example/ui/screens/UpiCreatorTipSheet.kt` (line 87), `/app/src/main/java/com/example/ui/viewmodel/VibeoMaxViewModel.kt` (lines 1929–1977), `/app/src/main/java/com/example/data/model/VibeoModels.kt` (lines 64, 205, 893)
- **Evidence:**
  - `PaymentRepository.kt:145–146` writes `upiRef` and `gatewayResponseRaw`, whereas `firestore.rules:384` validates `utrNumber`, and `payment_transactions` lacks a strict `hasOnly(...)` schema check and idempotency key enforcement.
  - Hardcoded personal UPI ID `"8269206563@fam"` is used as default fallback across 10+ locations; tipping a creator without a configured UPI ID silently routes funds to a hardcoded personal ID.
  - `ExclusiveFeaturesModals.kt:340–369` parses arbitrary numbers from coupon strings client-side to compute discounts, while `verifyBadgeWithUpiUtr` still sends full undiscounted `amountInr`.
  - `VibeoMaxViewModel.kt:1954–1963` sets `isVerified = true` directly in local client state upon HTTP boolean return rather than waiting for authoritative server-updated Firestore user profile state.
- **Root Cause:** Client-side monetization prototype without strict server-authoritative entitlement gating or merchant config separation.
- **Impact:** Misrouted funds, payment record validation failures, replay/duplicate UTR abuse, and client-side badge/coupon manipulation.
- **Proposed Solution:**
  1. Align `payment_transactions` schema 1:1 between `PaymentRepository` and `firestore.rules` with `hasOnly(...)`, deterministic idempotent transaction IDs (`tx_<uid>_<utrHash>` or `idempotencyKey`), strict client-create statuses (`PENDING_SERVER_VERIFICATION`, `UNVERIFIED`, `FAILED`), and server/admin-only `VERIFIED`/`REFUNDED` transitions.
  2. Remove hardcoded `"8269206563@fam"` fallback from creator profiles and `UpiCreatorTipSheet` (block tipping cleanly with clear UI notice if a creator has not configured their own valid UPI ID; route platform plan UPI via BuildConfig `PLATFORM_MERCHANT_UPI_ID` / server config only, never a hardcoded personal ID).
  3. Stop mutating `isVerified`, `isProCreator`, or `giftStarsCount` client-side as "verified"; treat payments as `PENDING_SERVER_VERIFICATION` until the authoritative Firestore user record reflects server-verified entitlements, and document the required server verification webhook in `docs/engineering/EXTERNAL_SERVICES.md`.
- **Verification Plan:** Emulator rules tests for payment forgery/status escalation + unit tests for UPI validation, idempotent key generation, and zero client entitlement self-granting.

---

### HIGH SEVERITY FINDINGS

#### [HIGH-01] Conflicting Dual-Write Cloud Sync Causing Duplicate Firestore Documents & `PERMISSION_DENIED` Loops
- **Severity:** `HIGH`
- **File Paths:** `/app/src/main/java/com/example/ui/viewmodel/VibeoMaxViewModel.kt` (lines 1100–1300, 2271–2291, 2500–2750, 3810–3920)
- **Evidence:**
  - `publishFromCreateStudio` calls both `syncPostToCloud(newPost)` (via `postRepository.publishPost`) AND `repository.createPost(...)` with two different IDs -> every publish writes duplicate records.
  - Same duplication happens for stories (`syncStoryToCloud` + `repository.createStory`) and comments (`syncCommentToCloud` + `repository.addComment`).
  - `togglePostLike` calls `syncPostToCloud(updatedPost)` which executes `.set()` on another user's post with `userId = currentUid`, directly triggering `PERMISSION_DENIED`.
  - OTA publishing (`lines 2271–2291`) writes illegal fields into `directory_profiles/__vibeo_global_ota_config__` and `shared_notifications/ota_release_*` that fail `firestore.rules`.
  - ViewModel attaches redundant snapshot listeners directly to Firestore on top of repository listeners.
- **Root Cause:** Incremental migration from `VibeoMaxRepository` to modular repositories left both paths active concurrently.
- **Impact:** Duplicate feed posts/stories/comments, wasted Firestore read/write quota, silent `PERMISSION_DENIED` errors, and UI state flicker.
- **Proposed Solution:** Consolidate every write onto a single canonical repository path using atomic Firestore `WriteBatch` / transactions and deterministic document IDs; move OTA config writes to admin-only `app_config` documents; eliminate redundant duplicate listeners.
- **Verification Plan:** Unit tests verifying single-write semantics + emulator parity verification.

#### [HIGH-02] Monolithic 4,302-Line `VibeoMaxViewModel.kt`
- **Severity:** `HIGH`
- **File Path:** `/app/src/main/java/com/example/ui/viewmodel/VibeoMaxViewModel.kt`
- **Evidence:** 4,302 lines handling 12+ unrelated domains (auth, profile, feed, reels, stories, DMs, WebRTC calling, creator publishing, payments, safety/moderation, settings, AI taste, OTA).
- **Root Cause:** Organic feature growth directly inside one ViewModel class.
- **Impact:** High regression risk, untestable business logic, excessive state coupling, and tangled coroutine lifecycles.
- **Proposed Solution:** Safely decompose into focused domain coordinators/controllers (`CallSessionCoordinator`, `MessagingCoordinator`, `EngagementCoordinator`, `MediaPublishCoordinator`, `SafetyModerationCoordinator`, `PaymentCoordinator`, `SettingsCoordinator`) owned by `VibeoMaxViewModel` so existing Compose screen signatures and navigation remain 100% preserved and unbroken.
- **Verification Plan:** Full Kotlin compilation (`compile_applet`) + targeted unit tests for each extracted coordinator.

#### [HIGH-03] Room Database Destructive Downgrade, Missing Migrations, & In-Memory-Only Offline Outbox
- **Severity:** `HIGH`
- **File Paths:** `/app/src/main/java/com/example/data/local/VibeoLocalDatabase.kt` (lines 321–348), `/app/src/main/java/com/example/data/repository/MessageRepository.kt` (line 41)
- **Evidence:**
  - `VibeoLocalDatabase.kt:343` configures `.fallbackToDestructiveMigrationOnDowngrade(true)` at `version = 1` with `exportSchema = false`.
  - `MessageRepository.pendingOutbox` is an in-memory `ConcurrentHashMap` that vanishes on process death.
  - `CachedPostEntity` and `CachedMessageEntity` omit `thumbnailUrl`, `aiTags`, `aiMood`, `senderUsername`, `recipientUid`, `participantUids`, `deliveryState`, and `clientMessageId`.
  - No `DraftEntity` table exists to preserve Creator Studio drafts across process death or upload failures.
- **Root Cause:** Initial local cache schema was never upgraded with formal migrations or durable offline queue tables.
- **Impact:** Offline messages and creator drafts are permanently lost on app restart; cached posts/messages lose metadata offline; schema changes risk wiping user caches.
- **Proposed Solution:**
  1. Upgrade Room DB to `version = 2` with an explicit non-destructive `MIGRATION_1_2` (`ALTER TABLE` + `CREATE TABLE`) and remove destructive migration fallbacks.
  2. Add `PendingOfflineActionEntity` (for durable offline messages/engagement retries) and `CreatorDraftEntity` (for Studio draft preservation) plus bounded cache eviction queries.
  3. Wire `MessageRepository` outbox flush to Room `PendingOfflineActionDao` with deduplication by `clientMessageId`.
- **Verification Plan:** Robolectric/JVM Room migration & CRUD tests verifying v1 -> v2 preserves existing rows and offline queue survives re-open.

#### [HIGH-04] Media Upload Pipeline Writes Local `file://` URIs to Cloud & Lacks Retry/Deduplication/Orphan Cleanup
- **Severity:** `HIGH`
- **File Paths:** `/app/src/main/java/com/example/data/repository/MediaRepository.kt`, `/app/src/main/java/com/example/ui/viewmodel/VibeoMaxViewModel.kt` (lines 3733–3924)
- **Evidence:**
  - `publishFromCreateStudio` saves local `file://` paths directly to Firestore posts/stories instead of uploading them via `MediaRepository.uploadMedia(...)` first; `resolveCloudCompatibleMediaUrl` then substitutes stock Google sample video URLs for remote viewers.
  - `MediaRepository` lacks SHA-256 content-hash deduplication, exponential-backoff retry, safe image resizing/compression before upload, and automatic Storage file cleanup if Firestore metadata/post write fails.
- **Root Cause:** Storage upload was implemented in `MediaRepository` but never wired end-to-end into the publishing pipeline.
- **Impact:** Cross-device media appears broken or swapped with stock sample videos; failed publishes leave orphaned Storage objects; double-taps create duplicate uploads.
- **Proposed Solution:**
  1. Add `MediaUploadValidator`, content-hash deduplication, bounded image compression (`<= 1440px`, JPEG 82%), retry with exponential backoff, and rollback cleanup (`deleteStorageObject`) in `MediaRepository`.
  2. Wire `MediaPublishCoordinator` to upload local media to Firebase Storage before writing the Firestore post/story document, keeping the draft intact on failure so the user can retry cleanly without losing edits.
- **Verification Plan:** Unit tests for media validation, deduplication keys, retry behavior, and rollback cleanup.

#### [HIGH-05] Video & Audio Playback Lifecycle Leaks, Lack of Single-Video Coordination, & Data Saver Bypass
- **Severity:** `HIGH`
- **File Paths:** `/app/src/main/java/com/example/ui/components/VibeoMusicEngine.kt` (lines 809–850, 2983–3358), `/app/src/main/java/com/example/MainActivity.kt`
- **Evidence:**
  - `VibeoVideoPlayer` only plays local `file://` files via `VideoView`; remote `https://` Firebase Storage URLs fall back to a static image with a fake `LaunchedEffect` timer incrementing `progressFraction += 0.018f`!
  - No single active video player registry exists across Home Feed / Reels / Profile, allowing multiple players to compete for decoders.
  - `VibeoVideoPlayer` ignores `dataSaverMode` and `autoplayVideosWifiOnly`, and has no explicit playback error/retry UI state.
- **Root Cause:** Video player component was built around local preview files rather than full HTTPS streaming + lifecycle coordination.
- **Impact:** Remote videos don't play reliably, battery/memory drains on scroll, Data Saver setting is ignored for video, and users see fake progress bars on broken streams.
- **Proposed Solution:**
  1. Extend `VibeoPlaybackCoordinator` to enforce a single active video owner (`claimVideoOwner`/`releaseVideoOwner`) alongside audio ownership.
  2. Upgrade `VibeoVideoPlayer` to stream both local `file://` and remote `https://` video URIs with `MediaPlayer`/`VideoView`, real position polling (remove fake `+= 0.018f` timer), explicit `LOADING`/`PLAYING`/`PAUSED`/`ERROR` states with tap-to-retry, Data Saver tap-to-play gating, and lifecycle `ON_PAUSE`/`ON_STOP` pause/release.
- **Verification Plan:** Unit tests for `VibeoPlaybackCoordinator` single-owner handoff + compile verification.

#### [HIGH-06] Missing Push Notifications / FCM Groundwork, Android 13+ Permission, & Deep Link Routing
- **Severity:** `HIGH`
- **File Paths:** `/app/src/main/AndroidManifest.xml`, `/app/src/main/java/com/example/MainActivity.kt`, `/app/src/main/java/com/example/data/repository/NotificationRepository.kt`
- **Evidence:**
  - `AndroidManifest.xml` does NOT declare `android.permission.POST_NOTIFICATIONS`.
  - No notification channels (`messages`, `message_requests`, `calls`, `social`), no `users/{uid}/fcm_tokens/{tokenId}` rules or token cleanup on logout, no deep-link intent parsing in `MainActivity.kt`, and `NotificationRepository.createNotification` writes `"id"` inside the Firestore map (conflicting with `@DocumentId`).
- **Root Cause:** Notification feature was built only as an in-app Firestore activity feed without OS notification infrastructure.
- **Impact:** Android 13+ blocks notifications silently, no OS channel categorization, stale tokens survive logout, and tapping notifications cannot deep-link to chats/posts/calls.
- **Proposed Solution:**
  1. Add `POST_NOTIFICATIONS` permission in `AndroidManifest.xml` with Compose runtime permission flow (`Build.VERSION.SDK_INT >= 33`).
  2. Create `VibeoNotificationManager` (4 Android O+ channels, privacy-respecting lock-screen/preview redaction, deep-link `PendingIntent` extras) and `FcmTokenRepository` + `VibeoFirebaseMessagingService` (if `firebase-messaging` resolves via BoM) with token registration/refresh and logout deletion.
  3. Fix `NotificationRepository` to omit `"id"` inside document maps and handle deep-link intents in `MainActivity.kt`. Document server FCM sender architecture in `EXTERNAL_SERVICES.md` (never faking remote pushes).
- **Verification Plan:** Rules tests for `fcm_tokens` owner-only access + unit tests for deep-link parsing and privacy preview redaction.

#### [HIGH-07] Private Account & Follow Request Workflow Not Enforced
- **Severity:** `HIGH`
- **File Paths:** `/firestore.rules`, `/app/src/main/java/com/example/data/repository/FollowRepository.kt`, `/app/src/main/java/com/example/ui/viewmodel/VibeoMaxViewModel.kt`
- **Evidence:**
  - `isPrivateAccount` exists as a toggle on user profiles, yet `FollowRepository.followUser` immediately creates an active follow edge without checking privacy, and no `follow_requests` collection or approval flow exists.
- **Root Cause:** Privacy toggle was persisted as a UI flag without backend follow-request gating.
- **Impact:** Any user can instantly follow a private account without approval.
- **Proposed Solution:**
  1. Add `follow_requests/{requestId}` collection & strict rules (requester creates `PENDING`; target owner accepts/declines; requester can cancel).
  2. Wire `FollowRepository` and UI to create a `follow_requests` document when target `isPrivateAccount == true`, allow target owner to accept (atomically creating `shared_follows` edge + marking request `ACCEPTED`) or decline, and route non-follower DMs to private accounts into the `REQUEST` (Message Requests) inbox.
- **Verification Plan:** Emulator rules tests for follow request creation/approval/rejection + unit tests.

---

### MEDIUM SEVERITY FINDINGS

#### [MED-01] Silent Exception Swallowing Across Repositories & WebRTC Manager
- **Severity:** `MEDIUM`
- **File Paths:** `/app/src/main/java/com/example/data/repository/VibeoMaxRepository.kt`, `/app/src/main/java/com/example/calling/VibeoWebRtcCallManager.kt`
- **Evidence:** 15+ empty `catch (_: Exception) {}` / `catch (_: Throwable) {}` blocks swallow Firestore permission errors, network failures, and coroutine cancellations.
- **Root Cause:** Defensive try/catch blocks added without structured logging or `CancellationException` rethrow.
- **Impact:** Silent failures, impossible debugging, broken optimistic rollback, and potential coroutine cancellation leaks.
- **Proposed Solution:** Always rethrow `CancellationException`, log structured diagnostic warnings via `Log.w`, and surface failures cleanly via `Result<T>` / UI error banners.
- **Verification Plan:** Code audit + unit tests confirming error propagation.

#### [MED-02] Main-Thread `SharedPreferences` JSON Parsing on Every Tab Switch
- **Severity:** `MEDIUM`
- **File Path:** `/app/src/main/java/com/example/ui/viewmodel/VibeoMaxViewModel.kt` (`refreshCrossAccountData`, `selectTab`)
- **Evidence:** Synchronous reads and JSON deserialization of `CrossAccountDirectoryStore` execute on `Dispatchers.Main` inside `selectTab(...)`.
- **Root Cause:** Legacy local store invoked directly inside synchronous UI event handlers.
- **Impact:** Frame drops/jank when switching tabs on lower-end devices.
- **Proposed Solution:** Dispatch `CrossAccountDirectoryStore` reads/writes onto `Dispatchers.IO` inside coroutine scopes.
- **Verification Plan:** Code verification + coroutine dispatcher review.

#### [MED-03] Data Saver & Performance Mode (`LITE`/`BALANCED`/`MAX`) Incomplete Parity + `collectAsState()` Lifecycle Usage
- **Severity:** `MEDIUM`
- **File Paths:** `/app/src/main/java/com/example/MainActivity.kt` (lines 70–140), `/app/src/main/java/com/example/ui/components/VibeoMusicEngine.kt`
- **Evidence:** `MainActivity.kt` uses `collectAsState()` instead of `collectAsStateWithLifecycle()`; Coil image loading does not adapt to `dataSaverMode` or `UiPerformanceMode`.
- **Root Cause:** Personalization toggles were wired primarily to glass blur/animation modifiers rather than media/image/lifecycle layers.
- **Impact:** Background state collection wastes battery and Data Saver doesn't materially reduce media bandwidth.
- **Proposed Solution:** Switch to `collectAsStateWithLifecycle()` in `MainActivity.kt` and key screens; propagate `LocalDataSaverMode` / `LocalUiPerformanceMode` so video autoplay is gated and image requests scale cleanly under Data Saver / Lite mode.
- **Verification Plan:** Compilation + unit tests for media quality/autoplay policy helper.

#### [MED-04] Accessibility Touch Targets (< 48dp) & Creator Studio Double-Tap Publish Risk
- **Severity:** `MEDIUM`
- **File Paths:** `/app/src/main/java/com/example/ui/screens/AuthScreen.kt` (line 2027), `/app/src/main/java/com/example/ui/screens/CreateStudioScreen.kt`, `/app/src/main/java/com/example/ui/screens/GlobalModalsAndSheets.kt`
- **Evidence:**
  - `AuthScreen.kt:2027` uses `Modifier.size(44.dp)` on an interactive button instead of `>= 48.dp`.
  - `CreateStudioScreen` Share button lacks an idempotent `isPublishing` lock + Room draft save, allowing double-tap duplicate posts and draft loss if upload fails.
- **Root Cause:** Minor sizing oversights and missing publish-in-flight state guard.
- **Impact:** Accessibility compliance failures and accidental duplicate uploads.
- **Proposed Solution:** Enforce `>= 48.dp` minimum touch targets and meaningful `contentDescription`/`testTag` on interactive controls; add `isPublishing` debounce guard + persistent Room draft auto-save/restore in `CreateStudioScreen`.
- **Verification Plan:** Code audit + Robolectric/unit test verification.

#### [MED-05] Broken Offline JVM Test (`VibeoMaxRepositoryRuleTest.kt`) & Thin `firestore.test.js` Coverage
- **Severity:** `MEDIUM`
- **File Paths:** `/app/src/test/java/com/example/data/repository/VibeoMaxRepositoryRuleTest.kt`, `/firestore.test.js`
- **Evidence:**
  - `VibeoMaxRepositoryRuleTest.kt` connects to hardcoded localhost emulators (ports 9099/8080) and fails `gradle :app:testDebugUnitTest` when emulators aren't running.
  - `firestore.test.js` has only 8 tests and omits tests for counters, DMs, calls, stories, Close Friends, blocks, reports, follow requests, FCM tokens, and payment validation.
- **Root Cause:** Rule tests were split awkwardly between Robolectric and minimal JS.
- **Impact:** CI/local `gradle :app:testDebugUnitTest` cannot pass cleanly offline, and critical security regressions go untested.
- **Proposed Solution:** Expand `firestore.test.js` into a comprehensive 35+ test suite run against the Firestore emulator on port `8085`, and fix `VibeoMaxRepositoryRuleTest.kt` so unit/Robolectric tests run deterministically offline without live emulator dependencies (while preserving full unit coverage of repository serialization/validation).
- **Verification Plan:** `FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js` (100% pass) AND `gradle :app:testDebugUnitTest` (100% pass).

---

### LOW SEVERITY FINDINGS

#### [LOW-01] Missing Engineering Documentation Suite
- **Severity:** `LOW`
- **File Paths:** `/docs/engineering/*` (missing)
- **Evidence:** No `docs/` directory existed at baseline.
- **Root Cause:** Documentation had not yet been written for security architecture, external services (TURN, Payment webhook, FCM backend), or release readiness.
- **Proposed Solution:** Author complete, truthful engineering documentation in `docs/engineering/` across Phases A–I.
- **Verification Plan:** Confirm all 7 required docs exist and match exact verified code and test results.

---

## 3. Phased Remediation Roadmap

| Phase | Target Findings | Primary Deliverables |
| :--- | :--- | :--- |
| **Phase A (Complete)** | Baseline Audit | `docs/engineering/BASELINE_AUDIT.md` |
| **Phase B (Next)** | CRIT-01..07, CRIT-09, HIGH-07 | Hardened `firestore.rules`, `storage.rules`, `firebase-blueprint.json`, comprehensive `firestore.test.js` (emulator verified), `DeployRules` |
| **Phase C** | HIGH-01, HIGH-02, HIGH-03, MED-01, MED-02 | Eliminate duplicate cloud writes, Room v1→v2 non-destructive migration + persistent offline queue/drafts, modularize `VibeoMaxViewModel` into focused coordinators |
| **Phase D** | CRIT-05, HIGH-04, HIGH-05, MED-04 | Harden `MediaRepository` (dedup/retry/compression/cleanup), single-owner HTTPS `VibeoVideoPlayer`, 24h & Close Friends stories, Studio draft preservation |
| **Phase E** | CRIT-04 | Strict `CallStateMachine`, caller/callee signaling split, ringing/ICE timeouts, `BUSY` handling, WebRTC cleanup |
| **Phase F** | CRIT-07, CRIT-08, HIGH-06, HIGH-07 | FCM + `POST_NOTIFICATIONS` + channels + deep links, real Report/Block/Restrict/Moderation, Private Accounts + Follow Requests, real Account Deletion |
| **Phase G** | CRIT-09 | Payment schema parity, remove hardcoded personal UPI fallback, server-authoritative entitlement gating, idempotency |
| **Phase H** | MED-03, MED-04, MED-05 | Data Saver & Performance Mode parity, `collectAsStateWithLifecycle`, accessibility >=48dp, full unit/Robolectric/rules tests & `compile_applet` |
| **Phase I** | LOW-01 | Complete `docs/engineering/` suite + 23-section Final Engineering Report |
