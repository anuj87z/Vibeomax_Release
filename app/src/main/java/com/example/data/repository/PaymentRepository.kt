package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.data.model.PaymentTransaction
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.vibeoFirestore
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.TimeUnit

data class PaymentVerificationOutcome(
    val transaction: PaymentTransaction,
    val isServerVerified: Boolean,
    val message: String
)

interface PaymentVerificationBackend {
    suspend fun verifyUpiTransaction(
        txId: String,
        utrNumber: String,
        amountInr: Int,
        purpose: String,
        payeeUpiId: String,
        couponCode: String,
        idempotencyKey: String,
        gatewayResponseRaw: String,
        idToken: String
    ): Result<Boolean>
}

class HttpPaymentVerificationBackend(
    private val endpointUrl: String = BuildConfig.PAYMENT_VERIFICATION_URL
) : PaymentVerificationBackend {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    override suspend fun verifyUpiTransaction(
        txId: String,
        utrNumber: String,
        amountInr: Int,
        purpose: String,
        payeeUpiId: String,
        couponCode: String,
        idempotencyKey: String,
        gatewayResponseRaw: String,
        idToken: String
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val cleanUrl = endpointUrl.trim()
        if (!PaymentRepository.isPaymentBackendConfigured(cleanUrl)) {
            return@withContext Result.failure(
                IllegalStateException("HTTPS payment verification backend URL not configured")
            )
        }
        return@withContext try {
            val payload = JSONObject().apply {
                put("txId", txId)
                put("utrNumber", utrNumber)
                put("amountInr", amountInr)
                put("currency", "INR")
                put("purpose", purpose)
                put("payeeUpiId", payeeUpiId)
                put("couponCode", couponCode)
                put("idempotencyKey", idempotencyKey)
                put("gatewayResponseRaw", gatewayResponseRaw)
            }.toString()
            val req = Request.Builder()
                .url(cleanUrl)
                .header("Authorization", "Bearer $idToken")
                .header("Idempotency-Key", idempotencyKey)
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            client.newCall(req).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    Result.failure(IllegalStateException("Verification server returned HTTP ${response.code}"))
                } else {
                    Result.success(
                        PaymentRepository.validateBackendVerificationResponse(
                            bodyStr = bodyStr,
                            expectedTxId = txId,
                            expectedAmountInr = amountInr,
                            expectedPurpose = purpose,
                            expectedPayeeUpiId = payeeUpiId
                        )
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

class PaymentRepository(
    private val appContext: Context,
    private val db: FirebaseFirestore = appContext.vibeoFirestore(),
    private val verificationBackend: PaymentVerificationBackend = HttpPaymentVerificationBackend()
) {
    companion object {
        private const val TAG = "PaymentRepository"
        val ALLOWED_PURPOSES = setOf(
            "CREATOR_TIP",
            "BADGE_STANDARD",
            "BADGE_PREMIUM_MAX",
            "POST_BOOST"
        )
        private val UPI_ID_REGEX = Regex("^[a-zA-Z0-9._-]{2,64}@[a-zA-Z]{2,32}$")
        private val UTR_CLEAN_REGEX = Regex("^[A-Za-z0-9_-]{6,64}$")

        fun isPaymentBackendConfigured(url: String = BuildConfig.PAYMENT_VERIFICATION_URL): Boolean {
            val clean = url.trim()
            return clean.startsWith("https://", ignoreCase = true) && clean.length > "https://".length
        }

        /**
         * Strictly validates the JSON response from the payment verification backend.
         * Fail-closed: requires verified == true, status == "VERIFIED", and echoed txId / amountInr / currency
         * (plus purpose and payeeUpiId if echoed) to match the submitted transaction.
         */
        fun validateBackendVerificationResponse(
            bodyStr: String,
            expectedTxId: String,
            expectedAmountInr: Int,
            expectedPurpose: String,
            expectedPayeeUpiId: String = ""
        ): Boolean {
            if (bodyStr.isBlank()) return false
            return try {
                val json = JSONObject(bodyStr)
                if (!json.optBoolean("verified", false)) return false
                val status = json.optString("status", "").trim().uppercase()
                if (status != "VERIFIED") return false
                val echoedTxId = json.optString("txId", "").trim()
                if (echoedTxId != expectedTxId) return false
                if (!json.has("amountInr") || json.optInt("amountInr", -1) != expectedAmountInr) return false
                val echoedCurrency = json.optString("currency", "INR").trim().uppercase()
                if (echoedCurrency != "INR") return false
                val echoedPurpose = json.optString("purpose", "").trim()
                if (echoedPurpose.isNotEmpty() && echoedPurpose != expectedPurpose) return false
                val echoedPayee = json.optString("payeeUpiId", "").trim()
                if (expectedPayeeUpiId.isNotBlank() && echoedPayee.isNotEmpty() &&
                    !echoedPayee.equals(expectedPayeeUpiId.trim(), ignoreCase = true)
                ) return false
                true
            } catch (_: Exception) {
                false
            }
        }

        fun isValidUpiId(upiId: String): Boolean {
            val clean = upiId.trim()
            return clean.isNotBlank() && UPI_ID_REGEX.matches(clean)
        }

        fun isValidUtrOrRef(utr: String): Boolean {
            val clean = utr.trim()
            return clean.length in 6..64 && UTR_CLEAN_REGEX.matches(clean)
        }

        fun buildIdempotentTransactionId(
            payerUid: String,
            purpose: String,
            amountInr: Int,
            utrNumber: String,
            recipientUid: String
        ): String {
            val seed = "${payerUid.trim()}|${purpose.trim()}|$amountInr|${utrNumber.trim().uppercase()}|${recipientUid.trim()}"
            val hash = MessageDigest.getInstance("SHA-256")
                .digest(seed.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
                .take(24)
            val uidPrefix = payerUid.replace(Regex("[^A-Za-z0-9]"), "").take(8).ifBlank { "usr" }
            return "tx_${uidPrefix}_$hash"
        }
    }

    private val auth = Firebase.auth

    suspend fun submitUpiPaymentForVerification(
        amountInr: Int,
        purpose: String,
        upiRef: String,
        gatewayResponseRaw: String,
        payerUsername: String = "",
        recipientUid: String = "",
        recipientUsername: String = "",
        payeeUpiId: String = "",
        couponCode: String = "",
        gatewayConfirmedLocally: Boolean = false
    ): Result<PaymentVerificationOutcome> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Sign in with Google required to process verified payments"))

        if (amountInr !in 1..1_000_000) {
            return Result.failure(IllegalArgumentException("Amount must be between ₹1 and ₹10,00,000"))
        }
        val cleanPayeeUpi = payeeUpiId.trim()
        if (cleanPayeeUpi.isNotBlank() && !isValidUpiId(cleanPayeeUpi)) {
            return Result.failure(IllegalArgumentException("Invalid recipient UPI ID format"))
        }

        val safePurpose = purpose.trim()
        if (safePurpose !in ALLOWED_PURPOSES) {
            return Result.failure(IllegalArgumentException("Unsupported payment purpose: $safePurpose"))
        }
        val rawRef = upiRef.trim()
        val hasRealUtr = rawRef.isNotBlank() && isValidUtrOrRef(rawRef)
        if (gatewayConfirmedLocally && !hasRealUtr) {
            return Result.failure(IllegalArgumentException("Valid UPI UTR/reference number is required for verification"))
        }
        val cleanUtr = if (hasRealUtr) rawRef.take(64) else ""
        val idempotencyKey = if (cleanUtr.isNotBlank()) {
            buildIdempotentTransactionId(user.uid, safePurpose, amountInr, cleanUtr, recipientUid)
        } else {
            "tx_${UUID.randomUUID().toString().replace("-", "").take(24)}"
        }
        val txId = idempotencyKey

        // Client rule-compliant initial status — NEVER client-self-asserted VERIFIED
        val initialStatus = when {
            gatewayConfirmedLocally && cleanUtr.isNotBlank() -> "PENDING_SERVER_VERIFICATION"
            gatewayResponseRaw.isNotBlank() -> "PENDING_SERVER_VERIFICATION"
            else -> "UNVERIFIED"
        }

        return try {
            val docRef = db.collection("payment_transactions").document(txId)
            val existing = try {
                docRef.get().await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Idempotency pre-check failed (continuing to create): ${e.javaClass.simpleName}")
                null
            }

            if (existing != null && existing.exists()) {
                val existingTx = existing.toObject(
                    PaymentTransaction::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (existingTx != null) {
                    val alreadyVerified = existingTx.status == "VERIFIED"
                    return Result.success(
                        PaymentVerificationOutcome(
                            transaction = existingTx,
                            isServerVerified = alreadyVerified,
                            message = if (alreadyVerified) {
                                "Transaction already verified by server."
                            } else {
                                "Duplicate submission prevented. Current server status: ${existingTx.status}."
                            }
                        )
                    )
                }
            }

            // Strictly aligned 1:1 with `isValidPaymentTransaction` in firestore.rules
            val payload = hashMapOf<String, Any>(
                "txId" to txId,
                "payerUid" to user.uid,
                "recipientUid" to recipientUid.trim().take(128),
                "recipientUsername" to recipientUsername.trim().removePrefix("@").lowercase().take(60),
                "payeeUpiId" to cleanPayeeUpi.take(120),
                "amountInr" to amountInr,
                "currency" to "INR",
                "utrNumber" to cleanUtr,
                "purpose" to safePurpose,
                "couponCode" to couponCode.trim().uppercase().take(40),
                "status" to initialStatus,
                "idempotencyKey" to idempotencyKey,
                "gatewayResponseRaw" to gatewayResponseRaw.take(1000),
                "verificationError" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()

            var serverVerified = false
            var backendMsg = if (!isPaymentBackendConfigured()) {
                "Payment recorded. Premium will activate after manual verification."
            } else {
                "Transaction recorded ($initialStatus). Awaiting server verification."
            }

            if (isPaymentBackendConfigured() && initialStatus == "PENDING_SERVER_VERIFICATION") {
                val idToken = user.getIdToken(false).await().token.orEmpty()
                val verifyResult = verificationBackend.verifyUpiTransaction(
                    txId = txId,
                    utrNumber = cleanUtr,
                    amountInr = amountInr,
                    purpose = safePurpose,
                    payeeUpiId = cleanPayeeUpi,
                    couponCode = couponCode.trim().uppercase().take(40),
                    idempotencyKey = idempotencyKey,
                    gatewayResponseRaw = gatewayResponseRaw,
                    idToken = idToken
                )
                verifyResult.onSuccess { ok ->
                    // Re-read authoritative Firestore document and validate every critical field
                    val refreshed = try {
                        docRef.get().await()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Post-verification Firestore refresh failed: ${e.javaClass.simpleName}")
                        null
                    }
                    val authoritativeStatus = refreshed?.getString("status")
                    val authoritativeTxId = refreshed?.getString("txId")
                    val authoritativePayer = refreshed?.getString("payerUid")
                    val authoritativeAmount = refreshed?.getLong("amountInr")?.toInt()
                    val authoritativeCurrency = refreshed?.getString("currency") ?: "INR"
                    val authoritativePurpose = refreshed?.getString("purpose")
                    serverVerified = ok &&
                        authoritativeStatus == "VERIFIED" &&
                        authoritativeTxId == txId &&
                        authoritativePayer == user.uid &&
                        authoritativeAmount == amountInr &&
                        authoritativeCurrency == "INR" &&
                        authoritativePurpose == safePurpose
                    backendMsg = when {
                        serverVerified -> "Payment verified by server."
                        ok -> "Verification request accepted; awaiting Firestore status confirmation."
                        else -> "Server could not verify transaction yet; status remains pending."
                    }
                }.onFailure { err ->
                    Log.w(TAG, "Verification backend request failed: ${err.javaClass.simpleName}")
                    backendMsg = "Verification server unreachable; recorded as $initialStatus for reconciliation."
                }
            }

            val txModel = PaymentTransaction(
                id = txId,
                txId = txId,
                payerUid = user.uid,
                payerUsername = payerUsername,
                recipientUid = recipientUid.trim(),
                recipientUsername = recipientUsername.trim().removePrefix("@").lowercase(),
                payeeUpiId = cleanPayeeUpi,
                amountInr = amountInr,
                currency = "INR",
                purpose = safePurpose,
                utrNumber = cleanUtr,
                upiRef = cleanUtr,
                couponCode = couponCode.trim().uppercase().take(40),
                idempotencyKey = idempotencyKey,
                gatewayResponseRaw = gatewayResponseRaw.take(1000),
                status = if (serverVerified) "VERIFIED" else initialStatus
            )
            Result.success(
                PaymentVerificationOutcome(
                    transaction = txModel,
                    isServerVerified = serverVerified,
                    message = backendMsg
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "payment_transactions/$txId")
            Result.failure(e)
        }
    }

    suspend fun getMyPaymentHistory(limit: Long = 30L): Result<List<PaymentTransaction>> {
        val uid = auth.currentUser?.uid
            ?: return Result.success(emptyList())
        return try {
            val snapshot = db.collection("payment_transactions")
                .whereEqualTo("payerUid", uid)
                .limit(limit.coerceIn(1L, 50L))
                .get()
                .await()
            val list = snapshot.toObjects(
                PaymentTransaction::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "payment_transactions")
            Result.failure(e)
        }
    }
}
