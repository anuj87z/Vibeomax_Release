# Vibeo Max — Remote Push Notification Cloud Function Specification

> **Status:** Specification only. No Cloud Functions source code exists in this repository (`UNVERIFIED`). The Android client registers per-device FCM tokens in `/users/{uid}/fcm_tokens/{deviceId}`, creates Android notification channels, enforces lock-screen preview redaction, and parses deep links via `VibeoNotificationManager`.

## 1. Firestore Named Database Target

All Cloud Functions triggers MUST target the named Firestore database:
`ai-studio-android-vibeomax-6602c85d-cb12-47d7-8eaf-bd77c85fa66c`

## 2. Token Registry Schema

- **Path:** `/users/{uid}/fcm_tokens/{deviceId}`
- **Fields written by client (`FcmTokenRepository.kt`):**
  - `token`: FCM registration token (string, max 512 chars)
  - `platform`: `"ANDROID"`
  - `appVersion`: string
  - `updatedAt`: server timestamp
- **Cleanup rule:** On FCM error codes `messaging/registration-token-not-registered` or `messaging/invalid-registration-token`, the Cloud Function MUST delete `/users/{uid}/fcm_tokens/{deviceId}`.

## 3. Trigger Specifications

### A. Direct Message Push (`onDocumentCreated("shared_messages/{messageId}")`)
1. Resolve `recipientUid` from `participantUids` excluding `senderId`.
2. **Block & privacy gate:**
   - Check `/users/{recipientUid}/blocked_users/{senderId}` and `/users/{senderId}/blocked_users/{recipientUid}`. Abort silently if blocked.
   - Check `/users/{recipientUid}/restricted_users/{senderId}`. If restricted, route to `CHANNEL_REQUESTS` (`vibeo_message_requests`) silently or suppress alert.
3. Read `/users/{recipientUid}.showNotificationPreviews` (default `true`).
4. Build FCM **data** payload:
   ```json
   {
     "type": "CHAT",
     "id": "<threadId>",
     "username": "<senderUsername>",
     "title": "@<senderUsername>",
     "body": "<messageText truncated to 180 chars OR 'You have a new direct message' if showNotificationPreviews == false>"
   }
   ```
   - Android channel ID: `vibeo_messages` (or `vibeo_message_requests` if `isRequest == true`, using `type = "REQUEST"`).

### B. Incoming WebRTC Call Push (`onDocumentCreated("call_rooms/{callId}")`)
1. Trigger only when `status == "RINGING"`.
2. Verify neither `callerUid` nor `calleeUid` has blocked the other.
3. Send **high-priority data-only** FCM message (`android.priority = "high"`, `android.ttl = "30s"`):
   ```json
   {
     "type": "CALL",
     "id": "<callId>",
     "username": "<callerUsername>",
     "title": "Incoming call from @<callerUsername>",
     "body": "Tap to answer on Vibeo Max"
   }
   ```
   - Android channel ID: `vibeo_calls`.

### C. Social Activity Push (`onDocumentCreated("shared_notifications/{notifId}")`)
1. Read `targetUid` and verify actor is not blocked by `targetUid`.
2. Map activity to `type`: `"POST"` (with `id = postId`), `"PROFILE"` (with `username = actorUsername`), or `"NOTIFICATIONS"`.
3. Send FCM payload targeting Android channel ID `vibeo_social`.

## 4. Client Payload Handling Contract (`VibeoNotificationManager.kt`)

- `VibeoNotificationManager.handleRemoteNotificationPayload(context, data)` validates `type` plus non-blank `title`/`body` and required routing keys (`id` / `username`).
- Malformed or unknown payloads are safely ignored (`return false`) without throwing.
- Local lock-screen redaction (`formatPrivacySafeBody`) enforces `showNotificationPreviews` even if a payload contains plaintext.
