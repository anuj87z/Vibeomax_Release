package com.example.data.repository

import com.example.base.FirestoreEmulatorTestBase
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class VibeoMaxRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun createPost_andObservePosts_authenticatedOwner_succeeds() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val repository = VibeoMaxRepository(firestore)

        val createResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.createPost(
                creatorUsername = "alice_vibeo",
                creatorAvatar = "https://example.com/avatar.jpg",
                mediaUrls = "https://example.com/photo1.jpg",
                mediaType = "IMAGE",
                caption = "Mumbai Golden Hour #vibeomax",
                location = "Mumbai, India",
                audioTitle = "Original Audio",
                filterPreset = "Golden Hour"
            )
        }
        assertTrue(createResult.isSuccess)
        val postId = createResult.getOrThrow()
        assertTrue(postId.isNotEmpty())

        val emittedPosts = withTimeout(FLOW_TIMEOUT_MS) {
            repository.observePosts(aliceUid).first { list -> list.any { it.id == postId } }
        }
        assertTrue(emittedPosts.any { it.id == postId })
    }

    @Test
    fun getPostById_crossUserAccess_failsWithPermissionDenied() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val aliceRepo = VibeoMaxRepository(firestore)
        val postId = withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.createPost(
                creatorUsername = "alice_vibeo",
                creatorAvatar = "https://example.com/avatar.jpg",
                mediaUrls = "https://example.com/photo1.jpg",
                mediaType = "IMAGE",
                caption = "Private workspace post",
                location = "Delhi, India",
                audioTitle = "Original Audio",
                filterPreset = "Original"
            ).getOrThrow()
        }

        signInTestUser(BOB_EMAIL)
        val bobRepo = VibeoMaxRepository(firestore)
        val crossResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            bobRepo.getPostById(aliceUid, postId)
        }
        assertTrue(crossResult.isFailure)
        val firestoreEx = crossResult.exceptionOrNull()?.unwrapFirestoreException()
        assertNotNull(firestoreEx)
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreEx?.code)
    }

    @Test
    fun observePosts_unauthenticatedUser_failsWithPermissionDenied() = runBlocking {
        auth.signOut()
        val repository = VibeoMaxRepository(firestore)

        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                repository.observePosts("unauth_user_123").first()
            }
            fail("Expected exception for unauthenticated query")
        } catch (e: Exception) {
            val firestoreEx = e.unwrapFirestoreException()
            assertNotNull("Expected nested FirebaseFirestoreException, got $e", firestoreEx)
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreEx?.code)
        }
    }

    private companion object {
        const val ALICE_EMAIL = "alice@vibeomax.test"
        const val BOB_EMAIL = "bob@vibeomax.test"
        const val DEFAULT_TIMEOUT_MS = 5000L
        const val FLOW_TIMEOUT_MS = 4000L
    }
}
