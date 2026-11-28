# Vibeo Max — Oversized File Modularization Plan (Proposal Only)

> **Status:** Planning document only (Issue 5.6). No files were split in this pass to preserve all existing features, imports, and call sites without churn.

## 1. Inventory of Oversized Source Files

| File | Current Lines | Primary Concerns Mixed in Single File |
|---|---:|---|
| `app/src/main/java/com/example/ui/viewmodel/VibeoMaxViewModel.kt` | 4,494 | Auth/profile sync, feed/explore/reels state, stories, DMs, WebRTC call session bridging, payments/UPI, AI recommendations, settings/Liquid Glass prefs, notifications |
| `app/src/main/java/com/example/ui/screens/InstagramSettingsScreen.kt` | 4,417 | Settings navigation shell, iOS Control Center tiles, Accounts Center, Performance/Liquid Glass/Theme Customizer cards, Privacy/Security rows, Account Deletion, About 3D screen |
| `app/src/main/java/com/example/ui/screens/DirectMessagesAndCallScreen.kt` | 4,266 | Inbox + Message Requests + Secret Space tabs, Notes rail, Conversation row cards, Active chat thread composer/reactions/voice/media, WebRTC Video surface, Incoming Call & Active Call overlays |
| `app/src/main/java/com/example/ui/components/VibeoMusicEngine.kt` | 3,501 | Image/media URL normalization (`InstagramImageProcessor`), single-owner video playback (`VibeoPlaybackCoordinator`), PCM music synthesis (`RealMusicSynthesizer`), track catalog (`VibeoMusicCatalog`), Music Picker & Audio Page sheets, `VibeoVideoPlayer` |
| `app/src/main/java/com/example/ui/screens/GlobalModalsAndSheets.kt` | 3,444 | 11 distinct modal bottom sheets (Liquid Glass Control Center, Comments, Share, Post Options, Notifications, Creator Insights, Close Friends, Edit Profile, QR Card, Note Composer, Followers/Following) |

---

## 2. Proposed Extraction Plan (Low-Risk, Incremental Waves)

### Wave 1: `GlobalModalsAndSheets.kt` (3,444 -> ~11 focused files under `ui/screens/modals/`)
Pure Compose leaf sheets with minimal cross-dependencies; lowest regression risk.
- `LiquidGlassControlCenterSheet.kt` (lines 110–391)
- `CommentsDrawerSheet.kt` (lines 392–701)
- `ShareAndPostOptionsSheets.kt` (`SharePostSheet`, `PostOptionsBottomSheet`, `OptionRowItem`; lines 702–1091)
- `NotificationsActivitySheet.kt` (lines 1092–1263)
- `CreatorInsightsAnalyticsSheet.kt` (lines 1264–1668)
- `CloseFriendsManagerSheet.kt` (lines 1669–1766)
- `EditProfileModalSheet.kt` (lines 1767–2806)
- `VibeoQrAndNoteSheets.kt` (`VibeoQrCodeCardSheet`, `NoteComposerModalSheet`, `FollowersFollowingModalSheet`; lines 2807–3444)

### Wave 2: `VibeoMusicEngine.kt` (3,501 -> 5 cohesive domain/UI modules)
Separates non-UI engines from Compose sheets and removes unrelated image processing from the music file.
- `media/InstagramImageProcessor.kt` (lines 181–808)
- `media/VibeoPlaybackCoordinator.kt` + `ui/components/VibeoVideoPlayer.kt` (lines 809–880, 3015–3501)
- `audio/RealMusicSynthesizer.kt` (lines 881–1438)
- `audio/VibeoMusicCatalog.kt` (`SongTrackItem`, `formatMmSs`, catalog; lines 146–180, 1439–2105)
- `ui/screens/MusicSheets.kt` (`InstagramMusicPickerSheet`, `SongAudioPageSheet`; lines 2106–3014)

### Wave 3: `DirectMessagesAndCallScreen.kt` (4,266 -> 4 focused screens/components)
Decouples WebRTC call overlays from chat inbox & message thread rendering.
- `ui/screens/dm/DmInboxScreen.kt` (`DirectMessagesScreen`, `NoteBubbleColumn`, `ConversationRowCard`; lines 150–1143)
- `ui/screens/dm/ActiveChatConversationView.kt` (lines 1144–2942)
- `ui/screens/calls/IncomingCallOverlay.kt` (lines 2991–3162)
- `ui/screens/calls/ActiveCallOverlay.kt` (`WebRtcVideoSurface`, `CallSimulatorOverlay`; lines 2943–2990, 3163–4266)

### Wave 4: `InstagramSettingsScreen.kt` (4,417 -> 4 focused modules under `ui/screens/settings/`)
- `InstagramSettingsScreen.kt` (shell & section router)
- `SettingsThemeAndPerformanceCards.kt` (`IosControlCenterTile`, `PerformanceOptimizationSelectorCard`, `ThemeCustomizerCard`; lines 1932–2667)
- `SettingsReusableRows.kt` (`SettingsSectionHeader`, `AccountsCenterCard`, `SettingsActionRow`, `SettingsSwitchRow`, `SettingsCycleOptionRow`, `SettingsDivider`)
- `VibeoAbout3DScreen.kt` (lines 2908–4417)

### Wave 5: `VibeoMaxViewModel.kt` (4,494 -> Coordinator delegation matching existing `ui/viewmodel/coordinators/`)
Follows the existing proven pattern (`CallSessionCoordinator`, `SafetyPrivacyCoordinator`, `MediaPublishCoordinator`):
- Extract `FeedAndDiscoveryCoordinator` (posts/reels/stories pagination, followed-creator streams, AI For You ranking, Not Interested + Undo)
- Extract `MessagingCoordinator` (threads, message requests, Secret Space vault, typing indicators, offline outbox replay)
- Extract `MonetizationCoordinator` (UPI checkout submission, creator tips, payment history, coupon forwarding)
- Extract `PersonalizationCoordinator` (Liquid Glass state, OLED/theme presets, hidden words, daily limit prefs)
- Keep `VibeoMaxViewModel` as a thin facade exposing existing `StateFlow` properties and public method signatures so `NavGraph.kt` and all screens require zero breaking signature changes.

---

## 3. Verification Guardrails for Each Wave
1. Keep identical package names (`com.example.ui.screens` / `com.example.ui.components`) or add Kotlin `typealias` shims during transition so callers and tests (`ExampleRobolectricTest`, `VibeoSecurityAndArchitectureTest`) remain 100% source-compatible.
2. Run `gradle :app:testDebugUnitTest` and `compile_applet` after each wave before starting the next wave.
