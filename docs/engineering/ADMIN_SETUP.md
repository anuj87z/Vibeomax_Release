# Vibeo Max — Admin Account Setup Guide

This document reflects the ground-truth admin check implemented in `firestore.rules`.

## 1. How Admin Authorization Works (`firestore.rules`)

`firestore.rules` defines `isAdmin()` strictly as membership in the top-level `/admins/{uid}` collection:

```javascript
function isAdmin() {
  return isSignedIn()
    && exists(/databases/$(database)/documents/admins/$(request.auth.uid));
}
```

- **Important:** `firestore.rules` does **not** use `/admin_users/{uid}` and does **not** inspect a Firebase Auth custom claim (`request.auth.token.admin`).
- All client writes (`create`, `update`, `delete`) to `/admins/{uid}` are denied (`allow write: if false`). Admin documents can only be created via the Firebase Console or the Firebase Admin SDK.

## 2. Granting Admin Access in Firebase Console

1. Open the **Firebase Console** for project `gen-lang-client-0772477446`.
2. Navigate to **Authentication -> Users** and copy the target operator's **User UID**.
3. Navigate to **Firestore Database** and select the named database:
   `ai-studio-android-vibeomax-6602c85d-cb12-47d7-8eaf-bd77c85fa66c`
4. Click **Start collection** (or select existing collection `admins`).
5. Set **Document ID** to the exact Firebase Auth **User UID**.
6. Add audit metadata fields (example):
   - `role` (string): `"ADMIN"`
   - `grantedBy` (string): `"owner"`
   - `createdAt` (timestamp): current server time
7. Click **Save**.

## 3. Revoking Admin Access

1. In Firestore database `ai-studio-android-vibeomax-6602c85d-cb12-47d7-8eaf-bd77c85fa66c`, open collection `admins`.
2. Delete the document whose ID matches the operator's UID.
3. Revocation takes effect immediately on the next Firestore request (no ID token refresh delay).

## 4. Capabilities Granted to `/admins/{uid}`

- Read/write `/app_config/{docId}` (OTA release configuration).
- Read/update `/payment_transactions/{txId}` (e.g., transitioning `PENDING_SERVER_VERIFICATION` / `UNVERIFIED` -> `VERIFIED` / `FAILED` / `REFUNDED`).
- Update protected entitlement fields (`isVerified`, `premiumTier`, `verifiedUtrNumber`) on `/users/{uid}` and `/directory_profiles/{username}`.
- Read/update `/reports/{reportId}` and write `/moderation_actions/{actionId}`.
- Read private-account and blocked-user content for Trust & Safety review.
