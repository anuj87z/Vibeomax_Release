package com.example.ui.viewmodel.coordinators

import android.content.Context
import android.util.Log
import com.example.data.model.BlockedUserItem
import com.example.data.model.FollowRequestItem
import com.example.data.repository.AccountDeletionRepository
import com.example.data.repository.AccountDeletionResult
import com.example.data.repository.FcmTokenRepository
import com.example.data.repository.SafetyModerationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AccountDeletionUiState {
    data object Idle : AccountDeletionUiState
    data object InProgress : AccountDeletionUiState
    data object Deleted : AccountDeletionUiState
    data class RequiresReauth(val message: String) : AccountDeletionUiState
    data class Error(val message: String) : AccountDeletionUiState
}

/**
 * Coordinates Trust & Safety (reporting, blocking, restricting), private-account follow requests,
 * FCM device token registration/cleanup, and real account deletion.
 */
class SafetyPrivacyCoordinator(
    private val appContext: Context,
    private val scope: CoroutineScope,
    private val safetyRepository: SafetyModerationRepository = SafetyModerationRepository(appContext),
    private val accountDeletionRepository: AccountDeletionRepository = AccountDeletionRepository(appContext),
    private val fcmTokenRepository: FcmTokenRepository = FcmTokenRepository(appContext),
    private val isCloudAuthenticated: () -> Boolean,
    private val onShowToast: (String) -> Unit
) {
    companion object {
        private const val TAG = "SafetyPrivacyCoord"
    }

    private val _blockedUsers = MutableStateFlow<List<BlockedUserItem>>(emptyList())
    val blockedUsers: StateFlow<List<BlockedUserItem>> = _blockedUsers.asStateFlow()

    private val _blockedUserUids = MutableStateFlow<Set<String>>(emptySet())
    val blockedUserUids: StateFlow<Set<String>> = _blockedUserUids.asStateFlow()

    private val _blockedUsernames = MutableStateFlow<Set<String>>(emptySet())
    val blockedUsernames: StateFlow<Set<String>> = _blockedUsernames.asStateFlow()

    private val _restrictedUserUids = MutableStateFlow<Set<String>>(emptySet())
    val restrictedUserUids: StateFlow<Set<String>> = _restrictedUserUids.asStateFlow()

    private val _incomingFollowRequests = MutableStateFlow<List<FollowRequestItem>>(emptyList())
    val incomingFollowRequests: StateFlow<List<FollowRequestItem>> = _incomingFollowRequests.asStateFlow()

    private val _accountDeletionState = MutableStateFlow<AccountDeletionUiState>(AccountDeletionUiState.Idle)
    val accountDeletionState: StateFlow<AccountDeletionUiState> = _accountDeletionState.asStateFlow()

    private var blockedJob: Job? = null
    private var restrictedJob: Job? = null
    private var followReqJob: Job? = null

    fun startObservingSafetyStreams() {
        if (!isCloudAuthenticated()) return
        blockedJob?.cancel()
        blockedJob = scope.launch {
            safetyRepository.observeBlockedUsers().collect { list ->
                _blockedUsers.value = list
                _blockedUserUids.value = list.map { it.targetUid }.filter { it.isNotBlank() }.toSet()
                _blockedUsernames.value = list.map { it.targetUsername.lowercase() }.filter { it.isNotBlank() }.toSet()
            }
        }
        restrictedJob?.cancel()
        restrictedJob = scope.launch {
            safetyRepository.observeRestrictedUsers().collect { list ->
                _restrictedUserUids.value = list.map { it.targetUid }.filter { it.isNotBlank() }.toSet()
            }
        }
        followReqJob?.cancel()
        followReqJob = scope.launch {
            safetyRepository.observeIncomingFollowRequests().collect { requests ->
                _incomingFollowRequests.value = requests
            }
        }
    }

    fun stopObserving() {
        blockedJob?.cancel()
        restrictedJob?.cancel()
        followReqJob?.cancel()
    }

    fun isBlocked(uid: String, username: String = ""): Boolean {
        if (uid.isNotBlank() && uid in _blockedUserUids.value) return true
        val clean = username.trim().removePrefix("@").lowercase()
        return clean.isNotBlank() && clean in _blockedUsernames.value
    }

    fun submitReport(
        reporterUsername: String,
        targetType: String,
        targetId: String,
        targetUid: String,
        targetUsername: String,
        reason: String,
        details: String = ""
    ) {
        if (!isCloudAuthenticated()) {
            onShowToast("Sign in with Google to submit a safety report")
            return
        }
        scope.launch {
            safetyRepository.submitReport(
                reporterUsername = reporterUsername,
                targetType = targetType,
                targetId = targetId,
                targetUid = targetUid,
                targetUsername = targetUsername,
                reason = reason,
                details = details
            ).onSuccess {
                onShowToast("Report submitted. Thank you for helping keep Vibeo Max safe.")
            }.onFailure { err ->
                onShowToast(err.localizedMessage ?: "Could not submit report")
            }
        }
    }

    fun blockUser(targetUid: String, targetUsername: String, reason: String = "") {
        val cleanHandle = targetUsername.trim().removePrefix("@").lowercase()
        if (!isCloudAuthenticated() || targetUid.isBlank()) {
            onShowToast("Sign in with Google to block @$cleanHandle")
            return
        }
        scope.launch {
            safetyRepository.blockUser(targetUid, cleanHandle, reason)
                .onSuccess {
                    onShowToast("Blocked @$cleanHandle")
                }
                .onFailure { err ->
                    onShowToast(err.localizedMessage ?: "Unable to block user")
                }
        }
    }

    fun unblockUser(targetUid: String, targetUsername: String = "") {
        if (!isCloudAuthenticated() || targetUid.isBlank()) return
        scope.launch {
            safetyRepository.unblockUser(targetUid)
                .onSuccess {
                    val label = targetUsername.trim().removePrefix("@").ifBlank { "user" }
                    onShowToast("Unblocked @$label")
                }
                .onFailure { err ->
                    onShowToast(err.localizedMessage ?: "Unable to unblock user")
                }
        }
    }

    fun restrictUser(targetUid: String, targetUsername: String) {
        val cleanHandle = targetUsername.trim().removePrefix("@").lowercase()
        if (!isCloudAuthenticated() || targetUid.isBlank()) return
        scope.launch {
            safetyRepository.restrictUser(targetUid, cleanHandle)
                .onSuccess {
                    onShowToast("Restricted @$cleanHandle")
                }
                .onFailure { err ->
                    onShowToast(err.localizedMessage ?: "Unable to restrict user")
                }
        }
    }

    fun unrestrictUser(targetUid: String, targetUsername: String = "") {
        if (!isCloudAuthenticated() || targetUid.isBlank()) return
        scope.launch {
            safetyRepository.unrestrictUser(targetUid)
                .onSuccess {
                    val label = targetUsername.trim().removePrefix("@").ifBlank { "user" }
                    onShowToast("Unrestricted @$label")
                }
        }
    }

    fun acceptFollowRequest(request: FollowRequestItem) {
        if (!isCloudAuthenticated()) return
        scope.launch {
            safetyRepository.acceptFollowRequest(request)
                .onSuccess { onShowToast("Accepted @${request.requesterUsername}'s follow request") }
                .onFailure { err -> onShowToast(err.localizedMessage ?: "Could not accept request") }
        }
    }

    fun declineFollowRequest(request: FollowRequestItem) {
        if (!isCloudAuthenticated()) return
        scope.launch {
            safetyRepository.declineFollowRequest(request.requesterUid)
                .onSuccess { onShowToast("Declined @${request.requesterUsername}'s follow request") }
                .onFailure { err -> onShowToast(err.localizedMessage ?: "Could not decline request") }
        }
    }

    fun deleteAccount(username: String, onDeletedComplete: () -> Unit) {
        if (_accountDeletionState.value == AccountDeletionUiState.InProgress) return
        _accountDeletionState.value = AccountDeletionUiState.InProgress
        scope.launch {
            try {
                fcmTokenRepository.unregisterCurrentDeviceToken()
                when (val result = accountDeletionRepository.deleteCurrentAccount(username)) {
                    is AccountDeletionResult.Success -> {
                        _accountDeletionState.value = AccountDeletionUiState.Deleted
                        onShowToast("Account permanently deleted and sent messages anonymized.")
                        onDeletedComplete()
                    }
                    is AccountDeletionResult.RequiresReauthentication -> {
                        val msg = "Please sign in with Google again recently before deleting your account."
                        _accountDeletionState.value = AccountDeletionUiState.RequiresReauth(msg)
                        onShowToast(msg)
                    }
                    is AccountDeletionResult.Failure -> {
                        _accountDeletionState.value = AccountDeletionUiState.Error(result.message)
                        onShowToast(result.message)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Account deletion failed", e)
                val msg = e.localizedMessage ?: "Account deletion failed"
                _accountDeletionState.value = AccountDeletionUiState.Error(msg)
                onShowToast(msg)
            }
        }
    }

    fun resetAccountDeletionState() {
        _accountDeletionState.value = AccountDeletionUiState.Idle
    }

    fun registerPushToken(token: String) {
        if (!isCloudAuthenticated() || token.isBlank()) return
        scope.launch {
            fcmTokenRepository.registerToken(token)
        }
    }

    suspend fun cleanupPushTokenOnSignOut() {
        fcmTokenRepository.unregisterCurrentDeviceToken()
    }
}
