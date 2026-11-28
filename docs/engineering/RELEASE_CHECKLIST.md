# Vibeo Max — Production Release Checklist

Use this checklist before promoting any Vibeo Max build from Internal Testing to Closed Beta or Google Play Production.

---

## 1. Build, Signing & Obfuscation Readiness
- [ ] `compile_applet` / `gradle :app:assembleRelease` succeeds cleanly with zero warnings treated as errors.
- [ ] `debug.keystore` and `signingConfigs` in `app/build.gradle.kts` remain intact and unmodified; production upload keystore is managed securely by CI/Play App Signing.
- [ ] R8/ProGuard keep rules verified for `@Serializable` navigation keys, Room entities/DAOs, Firestore data models, WebRTC native JNI bindings (`org.webrtc.**`), and Firebase AI Logic.
- [ ] `applicationId` (`com.aistudio.vibeomax.vxmkqp`) and `versionCode` / `versionName` incremented appropriately in `app/build.gradle.kts`.
- [ ] `metadata.json` app name matches `res/values/strings.xml` (`app_name`) and preserves `MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API`.

---

## 2. Security & Firebase Verification
- [ ] `firestore.rules` passes 100% of `firestore.test.js` emulator tests (`13/13` suites) and is deployed via `deploy_firebase`.
- [ ] `storage.rules` is deployed to Firebase Storage with strict MIME allowlists, size limits, and Close Friends / private media isolation.
- [ ] `firebase-blueprint.json` matches all live Firestore collections and schema invariants.
- [ ] Static security grep returns **0 matches** for `signInAnonymously`, `signInWithEmailAndPassword`, raw `Firebase.firestore` / `FirebaseFirestore.getInstance()`, hardcoded personal UPI IDs (`8269206563@fam`), and hardcoded API keys (`AIza...`).
- [ ] Firebase App Check (Play Integrity provider) is registered with the release SHA-256 certificate and enforced for Firestore, Storage, and Firebase AI Logic.
- [ ] Admin privileges are granted exclusively via Firebase Auth custom claims (`admin: true`) or server-managed `/admin_users/{uid}`.

---

## 3. External Backend Services & BuildConfig Endpoints
- [ ] `PAYMENT_VERIFICATION_URL` deployed, load-tested, and injected into release CI environment.
- [ ] `PLATFORM_MERCHANT_UPI_ID` and `PLATFORM_MERCHANT_NAME` configured to verified business merchant VPA.
- [ ] `TURN_CREDENTIAL_ENDPOINT` deployed with short-lived HMAC TURN credentials and verified across LTE/5G symmetric NATs.
- [ ] Cloud Functions FCM fan-out workers (`onMessageCreated`, `onCallRoomCreated`, `onActivityNotificationCreated`) deployed and verified on physical Android 13+ devices.
- [ ] Scheduled cleanup Cloud Functions deployed (24h expired story purge, stale `call_rooms` sweeper, Storage sweep on `/users/{uid}` deletion).

---

## 4. Google Play Policy & Android Compliance
- [ ] **Media Picker Compliance**: Uses zero-permission Android Photo Picker (`PickVisualMedia`); does NOT request broad `READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, or `READ_MEDIA_VIDEO` permissions.
- [ ] **Runtime Permissions**: Requests `CAMERA`, `RECORD_AUDIO`, and Android 13+ `POST_NOTIFICATIONS` at point of use with graceful denial handling.
- [ ] **Account Deletion Policy (Play Mandatory)**: In-app permanent Delete Account flow in Settings works end-to-end (deletes profile, posts, stories, comments, follows, media, local caches, Firebase Auth record; anonymizes sent DMs).
- [ ] **User-Generated Content (UGC) Safety**: In-app Report, Block, and Restrict actions are accessible from Post Options and Settings (`InstagramSettingsScreen`), writing to `/reports` and user safety subcollections.
- [ ] **Accessibility & UX**: All interactive controls meet minimum `48dp x 48dp` touch targets, include meaningful `contentDescription` values, support Edge-to-Edge `WindowInsets`, and preserve Liquid Glass & OLED themes.

---

## 5. Automated Testing Gates
- [ ] Firestore Emulator Rules Suite (`FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js`): **100% pass (0 failures)**.
- [ ] JVM & Robolectric Test Suite (`gradle :app:testDebugUnitTest`): **0 failures** across unit, Room migration (`MIGRATION_1_2`), WebRTC FSM, payment/media/notification/PIN security, AI recommendation, and Compose UI journeys.
- [ ] Physical Device Smoke Test (Pre-Production):
  - Google Sign-In & Sign-Out (verifying FCM token removal on sign-out).
  - Create Studio upload -> Storage -> Firestore publish -> rollback verification on airplane mode.
  - 2-device WebRTC Audio & Video Call (ringing, accept, mute, speaker/earpiece/Bluetooth, camera flip, ICE reconnect, reject, busy, hangup).
  - DM send/edit/delete/react, offline queue flush on reconnect, notification preview redaction, and notification tap deep linking.
  - Permanent account deletion + re-login check.

---

## 6. Rollout & Rollback Plan
1. **Stage 1 (Internal Track — 100% internal testers)**: Validate Crashlytics, ANRs, Firestore rule denial metrics, and media upload latencies for 48 hours.
2. **Stage 2 (Closed Beta — 5% staged rollout)**: Monitor WebRTC call setup success rate, Room v1 -> v2 upgrade crash rate (`0%` target), and UPI reconciliation latency.
3. **Stage 3 (Production — 10% -> 25% -> 50% -> 100%)**: Promote only when crash-free sessions >= 99.5% and payment reconciliation error rate < 0.1%.
4. **Rollback Procedure**:
   - Halt Play Console staged rollout immediately.
   - Do NOT downgrade Room schema version (maintain forward compatibility with `VibeoLocalDatabase` v2).
   - Keep `firestore.rules` backward-compatible for any active client versions in the field; use `/app_config/ota_release` `minSupportedVersionCode` only for mandatory security cutovers.
