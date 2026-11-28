package com.example.data.repository

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * AuthRepository provides the single trusted source of identity for cloud operations.
 * Offline preview users do not hold Firebase Auth sessions and must never gain cloud privileges.
 */
class AuthRepository(
    private val auth: FirebaseAuth = Firebase.auth
) {
    val currentUser: FirebaseUser?
        get() = auth.currentUser

    val currentUidOrNull: String?
        get() = auth.currentUser?.uid?.takeIf { it.isNotBlank() }

    val isCloudAuthenticated: Boolean
        get() = !currentUidOrNull.isNullOrBlank()

    fun requireAuthenticatedUid(): String {
        return currentUidOrNull
            ?: throw IllegalStateException("Google Sign-In required before performing cloud operations.")
    }

    fun observeAuthUser(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun signOut() {
        auth.signOut()
    }
}
