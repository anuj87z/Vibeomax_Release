package com.example.data.model

object VibeoSeedData {

    // Zero-state initialization: No fake stories, reels, posts, comments, messages, or notifications.
    fun defaultStories(userId: String): List<StoryItem> = emptyList()

    fun defaultPosts(userId: String): List<PostItem> = emptyList()

    fun defaultComments(userId: String): List<CommentItem> = emptyList()

    fun defaultMessages(userId: String): List<ChatMessageItem> = emptyList()

    fun defaultNotes(currentUserProfile: UserProfile): List<NoteBubbleItem> = listOf(
        NoteBubbleItem(
            username = currentUserProfile.username,
            fullName = "Your note",
            avatarUrl = currentUserProfile.avatarUrl,
            noteText = currentUserProfile.noteText.ifBlank { "Leave a note..." },
            musicTitle = currentUserProfile.noteMusic,
            isOnline = true,
            isCurrentUser = true
        )
    )

    fun defaultNotifications(): List<ActivityNotificationItem> = emptyList()

    fun defaultHighlights(): List<StoryHighlightAlbum> = emptyList()
}
