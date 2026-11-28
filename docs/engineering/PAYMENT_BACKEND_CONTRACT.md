# Vibeo Max — Payment Verification Backend Contract

> **Status:** Specification only. No live backend server code exists in this repository (`UNVERIFIED`). Until deployed and configured via `BuildConfig.PAYMENT_VERIFICATION_URL`, Vibeo Max records UPI transactions as `PENDING_SERVER_VERIFICATION` or `UNVERIFIED` and displays manual verification messaging.

## 1. Endpoint & Authentication

- **Method & URL:** `POST ${PAYMENT_VERIFICATION_URL}` (HTTPS only)
- **Headers:**
  - `Authorization: Bearer <Firebase Auth ID Token>` — MUST be verified server-side via Firebase Admin SDK `auth.verifyIdToken(token)` with `checkRevoked = true`.
  - `X-Firebase-AppCheck: <App Check Token>` (recommended when App Check enforcement is enabled).
  - `Idempotency-Key: <txId>` — MUST match `request.body.idempotencyKey` and `request.body.txId`.
  - `Content-Type: application/json; charset=utf-8`

## 2. Request JSON Schema (Matches `HttpPaymentVerificationBackend` in `PaymentRepository.kt`)

```json
{
  "txId": "tx_uid12345_a1b2c3d4e5f6a1b2c3d4e5f6",
  "utrNumber": "412345678901",
  "amountInr": 400,
  "currency": "INR",
  "purpose": "BADGE_PREMIUM_MAX",
  "payeeUpiId": "merchant@bank",
  "couponCode": "DIWALI100",
  "idempotencyKey": "tx_uid12345_a1b2c3d4e5f6a1b2c3d4e5f6",
  "gatewayResponseRaw": "txnId=...&Status=SUCCESS&ApprovalRefNo=412345678901"
}
```

### Allowed `purpose` Values (Aligned with `firestore.rules`)
- `CREATOR_TIP`
- `BADGE_STANDARD`
- `BADGE_PREMIUM_MAX`
- `POST_BOOST`

## 3. Authoritative Server Verification Steps

1. **Authenticate caller:** Extract `uid` from verified Firebase ID token.
2. **Load Firestore transaction:** Read `/payment_transactions/{txId}` from named Firestore database `ai-studio-android-vibeomax-6602c85d-cb12-47d7-8eaf-bd77c85fa66c`.
   - Reject `404` if missing; reject `403` if `doc.payerUid != uid`.
   - If `doc.status == "VERIFIED"`, return `200 OK` idempotently without re-granting entitlements.
   - Reject `409` if `doc.status in ["FAILED", "REFUNDED"]`.
3. **Validate pricing & coupon server-side:** Never trust client-discounted totals. Compute expected INR amount from server SKU catalog (`BADGE_STANDARD` = 200, `BADGE_PREMIUM_MAX` = 400, etc.) and server-managed coupon rules.
4. **Reconcile UTR with PSP / Bank API:** Confirm `utrNumber` settled to the expected merchant/creator VPA for at least `expectedAmountInr`, and confirm `utrNumber` has not been used by another `VERIFIED` transaction.
5. **Atomic Firestore Transaction (Admin SDK):**
   - Update `/payment_transactions/{txId}`:
     - `status = "VERIFIED"` (or `"FAILED"` with `verificationError` on mismatch)
     - `updatedAt = FieldValue.serverTimestamp()`
   - Grant entitlement atomically:
     - `BADGE_STANDARD`: update `/users/{uid}` and `/directory_profiles/{username}` with `isVerified = true`, `premiumTier = "STANDARD"`, `verifiedUtrNumber = utrNumber`.
     - `BADGE_PREMIUM_MAX`: update `/users/{uid}` and `/directory_profiles/{username}` with `isVerified = true`, `premiumTier = "PREMIUM_MAX"`, `verifiedUtrNumber = utrNumber`.
     - `POST_BOOST`: update `/shared_posts/{postId}` with `isSpotlightBoosted = true` and `guaranteedReachTarget`.
     - `CREATOR_TIP`: credit creator ledger and record tip receipt.

## 4. Response JSON Schema

### `200 OK`
```json
{
  "verified": true,
  "txId": "tx_uid12345_a1b2c3d4e5f6a1b2c3d4e5f6",
  "status": "VERIFIED"
}
```

### Error Responses
- `400 Bad Request`: Invalid payload, unsupported `purpose`, or invalid UTR format.
- `401 Unauthorized` / `403 Forbidden`: Invalid/expired Firebase ID token or `payerUid` mismatch.
- `409 Conflict`: UTR already redeemed or transaction in terminal `FAILED`/`REFUNDED` state.
- `502 Bad Gateway` / `503 Service Unavailable`: PSP reconciliation temporarily unavailable (client leaves doc in `PENDING_SERVER_VERIFICATION` for retry).

## 5. Authoritative Firestore Status Enum (`firestore.rules`)

- Client create allowed ONLY with: `PENDING_SERVER_VERIFICATION` or `UNVERIFIED`.
- Admin/server transitions allowed to: `VERIFIED`, `FAILED`, `REFUNDED`.
