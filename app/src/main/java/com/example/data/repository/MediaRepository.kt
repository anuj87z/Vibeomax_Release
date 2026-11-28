package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import com.example.data.model.MediaUploadProgress
import com.example.data.model.MediaUploadStage
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.vibeoFirestore
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.StorageMetadata
import com.google.firebase.storage.StorageReference
import com.google.firebase.storage.StorageTask
import com.google.firebase.storage.UploadTask
import com.google.firebase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

enum class MediaStorageBucket(val prefix: String, val maxBytes: Long) {
    POSTS("posts", 50L * 1024L * 1024L),
    STORIES("stories", 30L * 1024L * 1024L),
    AVATARS("avatars", 10L * 1024L * 1024L),
    PRIVATE_MEDIA("private_media", 25L * 1024L * 1024L)
}

class MediaRepository(
    private val appContext: Context,
    private val db: FirebaseFirestore = appContext.vibeoFirestore()
) {
    companion object {
        private const val TAG = "MediaRepository"
        const val MAX_IMAGE_BYTES = 10L * 1024L * 1024L
        const val MAX_VIDEO_BYTES = 50L * 1024L * 1024L
        const val MAX_AUDIO_BYTES = 25L * 1024L * 1024L
        const val MAX_IMAGE_DIMENSION_PX = 1440

        val ALLOWED_IMAGE_MIMES = setOf("image/jpeg", "image/jpg", "image/png", "image/webp", "image/heic", "image/heif")
        val ALLOWED_VIDEO_MIMES = setOf("video/mp4", "video/quicktime", "video/webm", "video/3gpp")
        val ALLOWED_AUDIO_MIMES = setOf("audio/mp4", "audio/m4a", "audio/mpeg", "audio/aac", "audio/ogg", "audio/webm", "audio/wav")

        fun normalizeMimeForStorageRules(rawMime: String): String = when (rawMime.trim().lowercase()) {
            "image/jpg" -> "image/jpeg"
            "audio/m4a" -> "audio/mp4"
            else -> rawMime.trim().lowercase()
        }

        /**
         * Resolves explicit Storage custom metadata `visibility` required by default-deny `storage.rules`
         * for `/posts/{userId}/<allPaths>`.
         */
        fun resolvePostVisibility(isPrivateAuthor: Boolean): String =
            if (isPrivateAuthor) "PRIVATE" else "PUBLIC"

        /**
         * Resolves explicit Storage custom metadata `visibility` required by default-deny `storage.rules`
         * for `/stories/{userId}/<allPaths>`.
         */
        fun resolveStoryVisibility(isCloseFriends: Boolean, isPrivateAccount: Boolean = false): String = when {
            isCloseFriends -> "CLOSE_FRIENDS"
            isPrivateAccount -> "PRIVATE"
            else -> "PUBLIC"
        }

        /**
         * Local defense-in-depth binary header (magic-byte) validation to reject spoofed MIME uploads
         * (e.g., HTML/SVG/scripts/executables renamed as .jpg/.mp4) before uploading to Storage.
         * NOTE: Authoritative malware/polyglot inspection still requires a trusted server-side
         * Cloud Function (`onObjectFinalized`) because Firebase Storage rules cannot inspect file bytes.
         */
        fun validateMagicBytes(headerBytes: ByteArray, declaredMimeType: String): Result<Unit> {
            val cleanMime = normalizeMimeForStorageRules(declaredMimeType)
            if (headerBytes.size < 4) {
                return Result.failure(IllegalArgumentException("Media file header is too short or corrupted"))
            }
            val b0 = headerBytes[0].toInt() and 0xFF
            val b1 = headerBytes[1].toInt() and 0xFF
            val b2 = headerBytes[2].toInt() and 0xFF
            val b3 = headerBytes[3].toInt() and 0xFF

            // Block obvious executable/script/markup payloads regardless of declared MIME
            val asciiPrefix = String(headerBytes, 0, minOf(headerBytes.size, 32), Charsets.US_ASCII).trimStart().lowercase()
            if (asciiPrefix.startsWith("<svg") ||
                asciiPrefix.startsWith("<?xml") ||
                asciiPrefix.startsWith("<!doctype") ||
                asciiPrefix.startsWith("<html") ||
                asciiPrefix.startsWith("<script") ||
                asciiPrefix.startsWith("#!") ||
                (b0 == 0x7F && b1 == 0x45 && b2 == 0x4C && b3 == 0x46) || // ELF
                (b0 == 0x4D && b1 == 0x5A) || // PE/MZ
                (b0 == 0x50 && b1 == 0x4B && b2 == 0x03 && b3 == 0x04) // ZIP/JAR/APK
            ) {
                return Result.failure(IllegalArgumentException("Disallowed file signature detected for $cleanMime"))
            }

            fun hasFtypBox(): Boolean =
                headerBytes.size >= 8 &&
                    headerBytes[4] == 'f'.code.toByte() &&
                    headerBytes[5] == 't'.code.toByte() &&
                    headerBytes[6] == 'y'.code.toByte() &&
                    headerBytes[7] == 'p'.code.toByte()

            val matches = when (cleanMime) {
                "image/jpeg" -> b0 == 0xFF && b1 == 0xD8 && b2 == 0xFF
                "image/png" -> headerBytes.size >= 8 &&
                    b0 == 0x89 && b1 == 0x50 && b2 == 0x4E && b3 == 0x47 &&
                    (headerBytes[4].toInt() and 0xFF) == 0x0D &&
                    (headerBytes[5].toInt() and 0xFF) == 0x0A &&
                    (headerBytes[6].toInt() and 0xFF) == 0x1A &&
                    (headerBytes[7].toInt() and 0xFF) == 0x0A
                "image/webp" -> headerBytes.size >= 12 &&
                    b0 == 0x52 && b1 == 0x49 && b2 == 0x46 && b3 == 0x46 &&
                    headerBytes[8] == 'W'.code.toByte() &&
                    headerBytes[9] == 'E'.code.toByte() &&
                    headerBytes[10] == 'B'.code.toByte() &&
                    headerBytes[11] == 'P'.code.toByte()
                "image/heic", "image/heif", "video/mp4", "video/quicktime", "video/3gpp", "audio/mp4" -> hasFtypBox()
                "video/webm", "audio/webm" -> b0 == 0x1A && b1 == 0x45 && b2 == 0xDF && b3 == 0xA3
                "audio/mpeg" -> (b0 == 0x49 && b1 == 0x44 && b2 == 0x33) || // ID3 tag
                    (b0 == 0xFF && (b1 and 0xE0) == 0xE0) // MPEG audio frame sync
                "audio/aac" -> (b0 == 0xFF && (b1 and 0xF0) == 0xF0) || hasFtypBox()
                "audio/ogg" -> b0 == 0x4F && b1 == 0x67 && b2 == 0x67 && b3 == 0x53 // OggS
                "audio/wav" -> headerBytes.size >= 12 &&
                    b0 == 0x52 && b1 == 0x49 && b2 == 0x46 && b3 == 0x46 &&
                    headerBytes[8] == 'W'.code.toByte() &&
                    headerBytes[9] == 'A'.code.toByte() &&
                    headerBytes[10] == 'V'.code.toByte() &&
                    headerBytes[11] == 'E'.code.toByte()
                else -> false
            }
            return if (matches) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalArgumentException("File bytes do not match declared MIME type ($cleanMime)"))
            }
        }

        fun validateFileMagicBytes(file: File, declaredMimeType: String): Result<Unit> {
            return try {
                val buf = ByteArray(32)
                val read = file.inputStream().use { it.read(buf) }
                if (read <= 0) {
                    Result.failure(IllegalArgumentException("Media file is empty"))
                } else {
                    validateMagicBytes(buf.copyOf(read), declaredMimeType)
                }
            } catch (e: Exception) {
                Result.failure(IllegalArgumentException("Unable to inspect media file header: ${e.javaClass.simpleName}"))
            }
        }

        fun isRetryableStorageError(error: Exception): Boolean {
            if (error is IllegalArgumentException || error is SecurityException || error is IllegalStateException) {
                return false
            }
            if (error is StorageException) {
                return when (error.errorCode) {
                    StorageException.ERROR_NOT_AUTHENTICATED,
                    StorageException.ERROR_NOT_AUTHORIZED,
                    StorageException.ERROR_CANCELED,
                    StorageException.ERROR_OBJECT_NOT_FOUND,
                    StorageException.ERROR_BUCKET_NOT_FOUND,
                    StorageException.ERROR_PROJECT_NOT_FOUND,
                    StorageException.ERROR_QUOTA_EXCEEDED -> false
                    else -> true
                }
            }
            return true
        }

        fun sha256Hex(bytes: ByteArray): String {
            return MessageDigest.getInstance("SHA-256")
                .digest(bytes)
                .joinToString("") { "%02x".format(it) }
        }

        fun sha256Hex(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    digest.update(buf, 0, read)
                }
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }
    }

    private val auth = Firebase.auth
    private val storage = Firebase.storage
    private val activeTasks = ConcurrentHashMap<String, StorageTask<UploadTask.TaskSnapshot>>()

    private val _uploadProgress = MutableStateFlow(MediaUploadProgress())
    val uploadProgress: StateFlow<MediaUploadProgress> = _uploadProgress.asStateFlow()

    fun isAllowedMimeAndSize(
        mimeType: String,
        sizeBytes: Long,
        bucket: MediaStorageBucket = MediaStorageBucket.POSTS
    ): Result<Unit> {
        val cleanMime = normalizeMimeForStorageRules(mimeType)
        if (sizeBytes <= 0L) {
            return Result.failure(IllegalArgumentException("Media file is empty"))
        }
        if (sizeBytes > bucket.maxBytes) {
            val mb = bucket.maxBytes / (1024L * 1024L)
            return Result.failure(IllegalArgumentException("File exceeds ${mb} MB limit for ${bucket.prefix}"))
        }
        if (bucket == MediaStorageBucket.AVATARS && cleanMime !in ALLOWED_IMAGE_MIMES) {
            return Result.failure(IllegalArgumentException("Avatars must be a valid image (JPEG/PNG/WEBP)"))
        }
        return when {
            cleanMime in ALLOWED_IMAGE_MIMES -> {
                if (sizeBytes > MAX_IMAGE_BYTES) {
                    Result.failure(IllegalArgumentException("Image exceeds 10 MB limit"))
                } else Result.success(Unit)
            }
            cleanMime in ALLOWED_VIDEO_MIMES -> {
                if (sizeBytes > MAX_VIDEO_BYTES) {
                    Result.failure(IllegalArgumentException("Video exceeds 50 MB limit"))
                } else Result.success(Unit)
            }
            cleanMime in ALLOWED_AUDIO_MIMES -> {
                if (sizeBytes > MAX_AUDIO_BYTES) {
                    Result.failure(IllegalArgumentException("Audio exceeds 25 MB limit"))
                } else Result.success(Unit)
            }
            else -> Result.failure(IllegalArgumentException("Unsupported media type: $cleanMime"))
        }
    }

    fun cancelUpload(uploadId: String) {
        activeTasks.remove(uploadId)?.cancel()
        if (_uploadProgress.value.uploadId == uploadId) {
            _uploadProgress.value = _uploadProgress.value.copy(
                stage = MediaUploadStage.CANCELLED,
                errorMessage = "Upload cancelled"
            )
        }
    }

    fun resetProgress() {
        _uploadProgress.value = MediaUploadProgress()
    }

    private fun downscaleBitmapIfNeeded(source: Bitmap): Bitmap {
        val maxDim = maxOf(source.width, source.height)
        if (maxDim <= MAX_IMAGE_DIMENSION_PX) return source
        val scale = MAX_IMAGE_DIMENSION_PX.toFloat() / maxDim.toFloat()
        val targetW = (source.width * scale).toInt().coerceAtLeast(1)
        val targetH = (source.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }

    suspend fun uploadPublicImageBitmap(
        bitmap: Bitmap,
        fileNamePrefix: String = "vibeo_img",
        jpegQuality: Int = 86,
        bucket: MediaStorageBucket = MediaStorageBucket.POSTS,
        isCloseFriends: Boolean = false,
        allowedUids: List<String> = emptyList(),
        isPrivateAuthor: Boolean = false
    ): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in with Google required for cloud media upload"))
        val uploadId = "up_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        var uploadedRef: StorageReference? = null
        return try {
            _uploadProgress.value = MediaUploadProgress(
                uploadId = uploadId,
                stage = MediaUploadStage.COMPRESSING,
                fraction = 0.1f
            )
            val (bytes, scaledW, scaledH, contentHash) = withContext(Dispatchers.Default) {
                val scaled = downscaleBitmapIfNeeded(bitmap)
                val baos = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, jpegQuality.coerceIn(65, 95), baos)
                val outBytes = baos.toByteArray()
                val w = scaled.width
                val h = scaled.height
                if (scaled !== bitmap && !scaled.isRecycled) {
                    scaled.recycle()
                }
                Quadruple(outBytes, w, h, sha256Hex(outBytes))
            }
            isAllowedMimeAndSize("image/jpeg", bytes.size.toLong(), bucket).getOrThrow()
            validateMagicBytes(bytes.copyOf(minOf(bytes.size, 32)), "image/jpeg").getOrThrow()

            val fileName = "${fileNamePrefix}_${contentHash.take(12)}_${System.currentTimeMillis()}.jpg"
            val storagePath = "${bucket.prefix}/$uid/$fileName"
            val storageRef = storage.reference.child(storagePath)
            val allAllowed = buildList {
                add(uid)
                addAll(allowedUids.filter { it.isNotBlank() })
            }.distinct()
            val metaBuilder = StorageMetadata.Builder()
                .setContentType("image/jpeg")
                .setCustomMetadata("ownerUid", uid)
                .setCustomMetadata("contentHash", contentHash)
            when (bucket) {
                MediaStorageBucket.POSTS -> {
                    metaBuilder.setCustomMetadata("visibility", resolvePostVisibility(isPrivateAuthor))
                    if (isPrivateAuthor && allAllowed.size > 1) {
                        metaBuilder.setCustomMetadata("allowedUids", allAllowed.joinToString(","))
                    }
                }
                MediaStorageBucket.STORIES -> {
                    metaBuilder.setCustomMetadata("visibility", resolveStoryVisibility(isCloseFriends, isPrivateAuthor))
                    metaBuilder.setCustomMetadata("isCloseFriends", if (isCloseFriends) "true" else "false")
                    if ((isCloseFriends || isPrivateAuthor) && allAllowed.size > 1) {
                        metaBuilder.setCustomMetadata("allowedUids", allAllowed.joinToString(","))
                    }
                }
                MediaStorageBucket.PRIVATE_MEDIA -> {
                    metaBuilder.setCustomMetadata("visibility", "PRIVATE")
                    if (allAllowed.size > 1) {
                        metaBuilder.setCustomMetadata("allowedUids", allAllowed.joinToString(","))
                    }
                }
                MediaStorageBucket.AVATARS -> Unit
            }
            val metadata = metaBuilder.build()

            _uploadProgress.value = MediaUploadProgress(
                uploadId = uploadId,
                stage = MediaUploadStage.UPLOADING,
                fraction = 0.2f,
                totalBytes = bytes.size.toLong()
            )

            retryWithBackoff(maxAttempts = 3) {
                val task = storageRef.putBytes(bytes, metadata)
                activeTasks[uploadId] = task
                task.addOnProgressListener { snap ->
                    val total = snap.totalByteCount.coerceAtLeast(1L)
                    val transferred = snap.bytesTransferred
                    _uploadProgress.value = MediaUploadProgress(
                        uploadId = uploadId,
                        stage = MediaUploadStage.UPLOADING,
                        fraction = (transferred.toFloat() / total.toFloat()).coerceIn(0.2f, 0.94f),
                        bytesTransferred = transferred,
                        totalBytes = total
                    )
                }
                task.await()
            }
            uploadedRef = storageRef
            activeTasks.remove(uploadId)

            val downloadUrl = storageRef.downloadUrl.await().toString()
            recordMediaMetadataInFirestore(
                fileName = fileName,
                storagePath = storagePath,
                uid = uid,
                downloadUrl = downloadUrl,
                thumbnailUrl = downloadUrl,
                mimeType = "image/jpeg",
                sizeBytes = bytes.size.toLong(),
                contentHash = contentHash,
                width = scaledW,
                height = scaledH,
                isPrivate = isCloseFriends || isPrivateAuthor || bucket == MediaStorageBucket.PRIVATE_MEDIA,
                allowedUids = allAllowed
            ).getOrThrow()

            _uploadProgress.value = MediaUploadProgress(
                uploadId = uploadId,
                stage = MediaUploadStage.COMPLETED,
                fraction = 1f,
                bytesTransferred = bytes.size.toLong(),
                totalBytes = bytes.size.toLong(),
                downloadUrl = downloadUrl,
                thumbnailUrl = downloadUrl
            )
            Result.success(downloadUrl)
        } catch (e: CancellationException) {
            activeTasks.remove(uploadId)?.cancel()
            throw e
        } catch (e: Exception) {
            activeTasks.remove(uploadId)
            // Rollback uploaded Storage blob if metadata commit failed
            uploadedRef?.let { ref ->
                runCatching { ref.delete().await() }.onFailure { delErr ->
                    Log.w(TAG, "Rollback storage delete failed for ${ref.path}: ${delErr.message}")
                }
            }
            _uploadProgress.value = MediaUploadProgress(
                uploadId = uploadId,
                stage = MediaUploadStage.FAILED,
                errorMessage = e.localizedMessage ?: "Image upload failed"
            )
            Result.failure(e)
        }
    }

    suspend fun uploadLocalMediaFile(
        file: File,
        mimeType: String,
        isPrivate: Boolean = false,
        recipientUid: String = "",
        thumbnailFile: File? = null,
        bucket: MediaStorageBucket = if (isPrivate) MediaStorageBucket.PRIVATE_MEDIA else MediaStorageBucket.POSTS,
        isCloseFriends: Boolean = false,
        allowedUids: List<String> = emptyList(),
        isPrivateAuthor: Boolean = false
    ): Result<Pair<String, String>> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in with Google required for cloud media upload"))
        if (!file.exists() || !file.canRead()) {
            return Result.failure(IllegalArgumentException("Local media file does not exist or cannot be read"))
        }
        val uploadId = "up_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val normalizedMime = normalizeMimeForStorageRules(mimeType)
        val effectiveBucket = if (isPrivate) MediaStorageBucket.PRIVATE_MEDIA else bucket
        var uploadedMainRef: StorageReference? = null
        var uploadedThumbRef: StorageReference? = null

        return try {
            _uploadProgress.value = MediaUploadProgress(
                uploadId = uploadId,
                stage = MediaUploadStage.VALIDATING,
                fraction = 0.05f
            )
            isAllowedMimeAndSize(normalizedMime, file.length(), effectiveBucket).getOrThrow()
            withContext(Dispatchers.IO) { validateFileMagicBytes(file, normalizedMime) }.getOrThrow()

            val contentHash = withContext(Dispatchers.IO) { sha256Hex(file) }
            val safeFileName = "${contentHash.take(10)}_${file.name.replace(Regex("[^A-Za-z0-9._-]"), "_")}".take(110)
            val storagePath = "${effectiveBucket.prefix}/$uid/$safeFileName"
            val storageRef = storage.reference.child(storagePath)

            val allAllowed = buildList {
                add(uid)
                if (recipientUid.isNotBlank()) add(recipientUid.trim())
                addAll(allowedUids.filter { it.isNotBlank() })
            }.distinct()

            fun buildBucketMetadata(contentType: String, includeHash: Boolean): StorageMetadata {
                val metaBuilder = StorageMetadata.Builder()
                    .setContentType(contentType)
                    .setCustomMetadata("ownerUid", uid)
                if (includeHash) {
                    metaBuilder.setCustomMetadata("contentHash", contentHash)
                }
                if (isPrivate && recipientUid.isNotBlank()) {
                    metaBuilder.setCustomMetadata("recipientUid", recipientUid.trim())
                }
                if ((isPrivate || isCloseFriends || isPrivateAuthor) && allAllowed.size > 1) {
                    metaBuilder.setCustomMetadata("allowedUids", allAllowed.joinToString(","))
                }
                when (effectiveBucket) {
                    MediaStorageBucket.POSTS -> {
                        metaBuilder.setCustomMetadata("visibility", resolvePostVisibility(isPrivateAuthor))
                    }
                    MediaStorageBucket.STORIES -> {
                        metaBuilder.setCustomMetadata("visibility", resolveStoryVisibility(isCloseFriends, isPrivateAuthor))
                        metaBuilder.setCustomMetadata("isCloseFriends", if (isCloseFriends) "true" else "false")
                    }
                    MediaStorageBucket.PRIVATE_MEDIA -> {
                        metaBuilder.setCustomMetadata("visibility", "PRIVATE")
                    }
                    MediaStorageBucket.AVATARS -> Unit
                }
                return metaBuilder.build()
            }

            val metadata = buildBucketMetadata(normalizedMime, includeHash = true)

            retryWithBackoff(maxAttempts = 3) {
                val task = storageRef.putFile(Uri.fromFile(file), metadata)
                activeTasks[uploadId] = task
                task.addOnProgressListener { snap ->
                    val total = snap.totalByteCount.coerceAtLeast(file.length()).coerceAtLeast(1L)
                    val transferred = snap.bytesTransferred
                    _uploadProgress.value = MediaUploadProgress(
                        uploadId = uploadId,
                        stage = MediaUploadStage.UPLOADING,
                        fraction = (transferred.toFloat() / total.toFloat()).coerceIn(0.1f, 0.88f),
                        bytesTransferred = transferred,
                        totalBytes = total
                    )
                }
                task.await()
            }
            uploadedMainRef = storageRef
            activeTasks.remove(uploadId)

            val downloadUrl = storageRef.downloadUrl.await().toString()
            var thumbUrl = ""
            if (thumbnailFile != null && thumbnailFile.exists() && thumbnailFile.length() > 0L) {
                withContext(Dispatchers.IO) { validateFileMagicBytes(thumbnailFile, "image/jpeg") }.getOrThrow()
                _uploadProgress.value = _uploadProgress.value.copy(
                    stage = MediaUploadStage.THUMBNAIL,
                    fraction = 0.92f
                )
                val thumbName = "thumb_${contentHash.take(10)}_${thumbnailFile.name.replace(Regex("[^A-Za-z0-9._-]"), "_")}".take(110)
                val thumbRef = storage.reference.child("${effectiveBucket.prefix}/$uid/$thumbName")
                val thumbMeta = buildBucketMetadata("image/jpeg", includeHash = false)
                retryWithBackoff(maxAttempts = 2) {
                    thumbRef.putFile(Uri.fromFile(thumbnailFile), thumbMeta).await()
                }
                uploadedThumbRef = thumbRef
                thumbUrl = thumbRef.downloadUrl.await().toString()
            }

            recordMediaMetadataInFirestore(
                fileName = safeFileName,
                storagePath = storagePath,
                uid = uid,
                downloadUrl = downloadUrl,
                thumbnailUrl = thumbUrl,
                mimeType = normalizedMime,
                sizeBytes = file.length(),
                contentHash = contentHash,
                width = 0,
                height = 0,
                isPrivate = isPrivate || isCloseFriends || isPrivateAuthor,
                allowedUids = allAllowed
            ).getOrThrow()

            _uploadProgress.value = MediaUploadProgress(
                uploadId = uploadId,
                stage = MediaUploadStage.COMPLETED,
                fraction = 1f,
                bytesTransferred = file.length(),
                totalBytes = file.length(),
                downloadUrl = downloadUrl,
                thumbnailUrl = thumbUrl
            )
            Result.success(downloadUrl to thumbUrl)
        } catch (e: CancellationException) {
            activeTasks.remove(uploadId)?.cancel()
            throw e
        } catch (e: Exception) {
            activeTasks.remove(uploadId)
            uploadedMainRef?.let { ref ->
                runCatching { ref.delete().await() }.onFailure { delErr ->
                    Log.w(TAG, "Rollback main storage delete failed: ${delErr.message}")
                }
            }
            uploadedThumbRef?.let { ref ->
                runCatching { ref.delete().await() }.onFailure { delErr ->
                    Log.w(TAG, "Rollback thumb storage delete failed: ${delErr.message}")
                }
            }
            _uploadProgress.value = MediaUploadProgress(
                uploadId = uploadId,
                stage = MediaUploadStage.FAILED,
                errorMessage = e.localizedMessage ?: "Media upload failed"
            )
            Result.failure(e)
        }
    }

    suspend fun deleteMediaByUrl(downloadUrl: String): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        return try {
            if (downloadUrl.startsWith("https://firebasestorage.googleapis.com") ||
                downloadUrl.startsWith("gs://")
            ) {
                storage.getReferenceFromUrl(downloadUrl).delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "deleteMediaByUrl failed: ${e.javaClass.simpleName}")
            Result.failure(e)
        }
    }

    suspend fun deleteMediaRecordByUrl(downloadUrl: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        if (downloadUrl.isBlank()) return Result.success(Unit)
        return try {
            val snap = db.collection("shared_media")
                .whereEqualTo("uploaderUid", uid)
                .whereEqualTo("storageUrl", downloadUrl)
                .limit(10)
                .get()
                .await()
            if (snap.documents.isNotEmpty()) {
                val batch = db.batch()
                snap.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "deleteMediaRecordByUrl skipped: ${e.javaClass.simpleName}")
            Result.failure(e)
        }
    }

    private suspend fun <T> retryWithBackoff(
        maxAttempts: Int = 3,
        initialDelayMs: Long = 500L,
        block: suspend () -> T
    ): T {
        var lastError: Exception? = null
        var currentDelay = initialDelayMs
        for (attempt in 1..maxAttempts) {
            try {
                return block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                if (!isRetryableStorageError(e) || attempt >= maxAttempts) {
                    throw e
                }
                Log.w(TAG, "Upload attempt $attempt/$maxAttempts failed (${e.javaClass.simpleName}), retrying in ${currentDelay}ms")
                delay(currentDelay)
                currentDelay = (currentDelay * 2).coerceAtMost(4000L)
            }
        }
        throw lastError ?: IllegalStateException("Upload failed after $maxAttempts attempts")
    }

    private suspend fun recordMediaMetadataInFirestore(
        fileName: String,
        storagePath: String,
        uid: String,
        downloadUrl: String,
        thumbnailUrl: String,
        mimeType: String,
        sizeBytes: Long,
        contentHash: String,
        width: Int,
        height: Int,
        isPrivate: Boolean,
        allowedUids: List<String>
    ): Result<Unit> {
        return try {
            val safeDocId = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_").take(120)
            val participantUids = buildList {
                add(uid)
                addAll(allowedUids.filter { it.isNotBlank() })
            }.distinct()
            val docRef = db.collection("shared_media").document(safeDocId)
            docRef.set(
                mapOf(
                    "mediaId" to safeDocId,
                    "uploaderUid" to uid,
                    "storagePath" to storagePath.take(500),
                    "storageUrl" to downloadUrl.take(1500),
                    "thumbnailUrl" to thumbnailUrl.take(1500),
                    "mimeType" to mimeType.take(100),
                    "contentHash" to contentHash.take(128),
                    "sizeBytes" to sizeBytes,
                    "width" to width,
                    "height" to height,
                    "durationMs" to 0L,
                    "isPrivate" to isPrivate,
                    "allowedUids" to participantUids,
                    "updatedAtMs" to System.currentTimeMillis(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "shared_media")
            Result.failure(e)
        }
    }

    private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
