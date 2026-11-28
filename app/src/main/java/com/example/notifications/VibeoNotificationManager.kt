package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

sealed class VibeoDeepLink {
    data class Chat(val threadId: String, val peerUsername: String) : VibeoDeepLink()
    data class Post(val postId: String) : VibeoDeepLink()
    data class Profile(val username: String) : VibeoDeepLink()
    data class IncomingCall(val callId: String) : VibeoDeepLink()
    data object Notifications : VibeoDeepLink()
    data class ExternalShare(
        val mediaUrisCsv: String,
        val sharedText: String,
        val mimeType: String
    ) : VibeoDeepLink()
    data class AppShortcut(val targetAction: String) : VibeoDeepLink()
}

/**
 * OS Notification Channel manager, privacy-respecting preview formatter,
 * and deep-link intent builder/parser for Vibeo Max.
 *
 * NOTE: Remote cross-device push delivery requires a trusted backend FCM sender
 * (Cloud Functions / server) dispatching payloads to /users/{uid}/fcm_tokens.
 * This manager handles Android O+ channels, Android 13+ permission checks,
 * privacy redaction, and deep-link navigation without faking remote push.
 */
object VibeoNotificationManager {
    const val CHANNEL_MESSAGES = "vibeo_messages"
    const val CHANNEL_REQUESTS = "vibeo_message_requests"
    const val CHANNEL_CALLS = "vibeo_calls"
    const val CHANNEL_SOCIAL = "vibeo_social"

    const val EXTRA_DEEP_LINK_TYPE = "vibeo_deep_link_type"
    const val EXTRA_DEEP_LINK_ID = "vibeo_deep_link_id"
    const val EXTRA_DEEP_LINK_USERNAME = "vibeo_deep_link_username"

    private const val PREFS_NOTIFICATIONS = "vibeo_notification_prefs"
    private const val KEY_SHOW_PREVIEWS = "show_notification_previews"
    private const val DEDUP_WINDOW_MS = 60_000L
    private const val MAX_DEDUP_ENTRIES = 128

    private val recentNotificationKeys = object : LinkedHashMap<String, Long>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Long>?): Boolean {
            return size > MAX_DEDUP_ENTRIES
        }
    }

    @Synchronized
    internal fun isDuplicateNotification(dedupKey: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (dedupKey.isBlank()) return false
        val previousMs = recentNotificationKeys[dedupKey]
        if (previousMs != null && (nowMs - previousMs) in 0L..DEDUP_WINDOW_MS) {
            return true
        }
        recentNotificationKeys[dedupKey] = nowMs
        return false
    }

    @Synchronized
    fun clearDeduplicationCacheForTesting() {
        recentNotificationKeys.clear()
    }

    fun shouldShowNotificationPreviews(context: Context): Boolean {
        return context.applicationContext
            .getSharedPreferences(PREFS_NOTIFICATIONS, Context.MODE_PRIVATE)
            .getBoolean(KEY_SHOW_PREVIEWS, true)
    }

    fun setShowNotificationPreviews(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NOTIFICATIONS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SHOW_PREVIEWS, enabled)
            .apply()
    }

    fun ensureChannelsCreated(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channels = listOf(
            NotificationChannel(
                CHANNEL_MESSAGES,
                "Direct Messages",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Direct chat messages and replies"
            },
            NotificationChannel(
                CHANNEL_REQUESTS,
                "Message Requests",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Message requests from people you do not follow"
            },
            NotificationChannel(
                CHANNEL_CALLS,
                "Audio & Video Calls",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Incoming WebRTC audio and video call alerts"
            },
            NotificationChannel(
                CHANNEL_SOCIAL,
                "Likes, Comments & Follows",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Social engagement, follow requests, and profile activity"
            }
        )
        nm.createNotificationChannels(channels)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    /**
     * Redacts sensitive DM/call body text when user disables notification previews.
     */
    fun formatPrivacySafeBody(
        channelId: String,
        rawBody: String,
        showPreviews: Boolean
    ): String {
        if (showPreviews) return rawBody.take(180)
        return when (channelId) {
            CHANNEL_MESSAGES -> "You have a new direct message"
            CHANNEL_REQUESTS -> "You have a new message request"
            CHANNEL_CALLS -> "Incoming call on Vibeo Max"
            else -> "New activity on Vibeo Max"
        }
    }

    fun buildDeepLinkIntent(context: Context, deepLink: VibeoDeepLink): Intent {
        return Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            when (deepLink) {
                is VibeoDeepLink.Chat -> {
                    putExtra(EXTRA_DEEP_LINK_TYPE, "CHAT")
                    putExtra(EXTRA_DEEP_LINK_ID, deepLink.threadId)
                    putExtra(EXTRA_DEEP_LINK_USERNAME, deepLink.peerUsername)
                }
                is VibeoDeepLink.Post -> {
                    putExtra(EXTRA_DEEP_LINK_TYPE, "POST")
                    putExtra(EXTRA_DEEP_LINK_ID, deepLink.postId)
                }
                is VibeoDeepLink.Profile -> {
                    putExtra(EXTRA_DEEP_LINK_TYPE, "PROFILE")
                    putExtra(EXTRA_DEEP_LINK_USERNAME, deepLink.username)
                }
                is VibeoDeepLink.IncomingCall -> {
                    putExtra(EXTRA_DEEP_LINK_TYPE, "CALL")
                    putExtra(EXTRA_DEEP_LINK_ID, deepLink.callId)
                }
                VibeoDeepLink.Notifications -> {
                    putExtra(EXTRA_DEEP_LINK_TYPE, "NOTIFICATIONS")
                }
                is VibeoDeepLink.ExternalShare -> {
                    putExtra(EXTRA_DEEP_LINK_TYPE, "EXTERNAL_SHARE")
                    putExtra(EXTRA_DEEP_LINK_ID, deepLink.mediaUrisCsv)
                    putExtra(EXTRA_DEEP_LINK_USERNAME, deepLink.sharedText)
                }
                is VibeoDeepLink.AppShortcut -> {
                    putExtra(EXTRA_DEEP_LINK_TYPE, "SHORTCUT")
                    putExtra(EXTRA_DEEP_LINK_ID, deepLink.targetAction)
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    fun parseDeepLink(intent: Intent?): VibeoDeepLink? {
        if (intent == null) return null
        val action = intent.action.orEmpty()

        // 1. Handle Android Home Screen App Shortcuts
        when (action) {
            "com.example.SHORTCUT_RECORD_REEL" -> return VibeoDeepLink.AppShortcut("RECORD_REEL")
            "com.example.SHORTCUT_DMS" -> return VibeoDeepLink.AppShortcut("DMS")
            "com.example.SHORTCUT_TRENDING" -> return VibeoDeepLink.AppShortcut("TRENDING")
        }

        // 2. Handle External Share Target (ACTION_SEND / ACTION_SEND_MULTIPLE)
        if (action == Intent.ACTION_SEND) {
            val mime = intent.type.orEmpty().ifBlank { "text/plain" }
            val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
            val singleUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, android.net.Uri::class.java)
            } else {
                intent.getParcelableExtra<android.net.Uri>(Intent.EXTRA_STREAM)
            }
            val clipUri = if (singleUri == null && intent.clipData != null && intent.clipData!!.itemCount > 0) {
                intent.clipData!!.getItemAt(0).uri
            } else {
                singleUri
            }
            val uriStr = clipUri?.toString()?.trim().orEmpty()
            if (uriStr.isNotBlank() || text.isNotBlank()) {
                return VibeoDeepLink.ExternalShare(
                    mediaUrisCsv = uriStr,
                    sharedText = text,
                    mimeType = mime
                )
            }
        } else if (action == Intent.ACTION_SEND_MULTIPLE) {
            val mime = intent.type.orEmpty().ifBlank { "image/*" }
            val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
            val uris: List<android.net.Uri> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, android.net.Uri::class.java).orEmpty()
            } else {
                intent.getParcelableArrayListExtra<android.net.Uri>(Intent.EXTRA_STREAM).orEmpty()
            }
            val urisCsv = uris.mapNotNull { it.toString().trim().takeIf { s -> s.isNotBlank() } }.joinToString("|")
            if (urisCsv.isNotBlank() || text.isNotBlank()) {
                return VibeoDeepLink.ExternalShare(
                    mediaUrisCsv = urisCsv,
                    sharedText = text,
                    mimeType = mime
                )
            }
        }

        // 3. Handle explicit Vibeo deep link extras
        val type = intent.getStringExtra(EXTRA_DEEP_LINK_TYPE)?.uppercase() ?: return null
        val id = intent.getStringExtra(EXTRA_DEEP_LINK_ID).orEmpty()
        val username = intent.getStringExtra(EXTRA_DEEP_LINK_USERNAME).orEmpty()
        return when (type) {
            "CHAT" -> if (id.isNotBlank() || username.isNotBlank()) VibeoDeepLink.Chat(id, username) else null
            "POST" -> if (id.isNotBlank()) VibeoDeepLink.Post(id) else null
            "PROFILE" -> if (username.isNotBlank()) VibeoDeepLink.Profile(username) else null
            "CALL" -> if (id.isNotBlank()) VibeoDeepLink.IncomingCall(id) else null
            "NOTIFICATIONS" -> VibeoDeepLink.Notifications
            "SHORTCUT" -> if (id.isNotBlank()) VibeoDeepLink.AppShortcut(id) else null
            "EXTERNAL_SHARE" -> if (id.isNotBlank() || username.isNotBlank()) {
                VibeoDeepLink.ExternalShare(id, username, intent.type.orEmpty())
            } else null
            else -> null
        }
    }

    /**
     * Safely validates and displays a remote FCM data payload.
     * Malformed payloads missing required keys (`type` or `title`/`body`) are ignored cleanly without throwing.
     */
    fun handleRemoteNotificationPayload(
        context: Context,
        data: Map<String, String>
    ): Boolean {
        val type = data["type"]?.trim()?.uppercase().orEmpty()
        val title = data["title"]?.trim().orEmpty()
        val body = data["body"]?.trim().orEmpty()
        if (type.isBlank() || (title.isBlank() && body.isBlank())) {
            return false
        }
        val targetId = data["id"]?.trim().orEmpty()
        val username = data["username"]?.trim().orEmpty()
        val (channelId, deepLink) = when (type) {
            "CHAT", "MESSAGE" -> {
                if (targetId.isBlank() && username.isBlank()) return false
                CHANNEL_MESSAGES to VibeoDeepLink.Chat(targetId, username)
            }
            "REQUEST", "MESSAGE_REQUEST" -> {
                if (targetId.isBlank() && username.isBlank()) return false
                CHANNEL_REQUESTS to VibeoDeepLink.Chat(targetId, username)
            }
            "CALL" -> {
                if (targetId.isBlank()) return false
                CHANNEL_CALLS to VibeoDeepLink.IncomingCall(targetId)
            }
            "POST" -> {
                if (targetId.isBlank()) return false
                CHANNEL_SOCIAL to VibeoDeepLink.Post(targetId)
            }
            "PROFILE" -> {
                if (username.isBlank()) return false
                CHANNEL_SOCIAL to VibeoDeepLink.Profile(username)
            }
            "SOCIAL", "NOTIFICATIONS" -> CHANNEL_SOCIAL to VibeoDeepLink.Notifications
            else -> return false
        }
        val dedupKey = data["dedupKey"]?.trim().orEmpty()
            .ifBlank { data["notificationId"]?.trim().orEmpty() }
            .ifBlank { "$type:$targetId:$username:${title.take(40)}:${body.take(40)}" }
        if (isDuplicateNotification(dedupKey)) {
            return false
        }
        val notificationId = (data["notificationId"]?.toIntOrNull()
            ?: "$type:$targetId:$username".hashCode()).let { if (it == 0) 1001 else it }
        return showNotification(
            context = context,
            notificationId = notificationId,
            channelId = channelId,
            title = title.ifBlank { "Vibeo Max" },
            body = body.ifBlank { title },
            showPreviews = shouldShowNotificationPreviews(context),
            deepLink = deepLink
        )
    }

    fun showNotification(
        context: Context,
        notificationId: Int,
        channelId: String,
        title: String,
        body: String,
        showPreviews: Boolean,
        deepLink: VibeoDeepLink
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannelsCreated(context)

        val safeBody = formatPrivacySafeBody(channelId, body, showPreviews)
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            buildDeepLinkIntent(context, deepLink),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(if (showPreviews) title.take(80) else "Vibeo Max")
            .setContentText(safeBody)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setVisibility(
                if (showPreviews) NotificationCompat.VISIBILITY_PRIVATE
                else NotificationCompat.VISIBILITY_SECRET
            )
            .setPriority(
                if (channelId == CHANNEL_CALLS || channelId == CHANNEL_MESSAGES)
                    NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
