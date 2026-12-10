package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.auth.PasswordHashUtil
import com.example.data.auth.ProfileSessionPrefs
import com.example.data.remote.UserProfileDoc
import com.example.data.repository.FinanceFirestoreRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ProfilesLoadState {
    data object Loading : ProfilesLoadState
    data class Ready(val profiles: List<UserProfileDoc>) : ProfilesLoadState
    data class Error(val message: String) : ProfilesLoadState
}

data class ProfileGateUiState(
    val loadState: ProfilesLoadState = ProfilesLoadState.Loading,
    val activeProfile: UserProfileDoc? = null,
    val rememberedProfileId: String? = null,
    val isQuickLoginEnabledForRemembered: Boolean = false,
    val errorMessage: String? = null,
    val isWorking: Boolean = false
)

class ProfileViewModel(
    private val repository: FinanceFirestoreRepository,
    private val currentUserId: String,
    appContext: Context
) : ViewModel() {

    private val sessionPrefs = ProfileSessionPrefs(appContext)
    private val activeProfileIdFlow = MutableStateFlow<String?>(null)
    private val rememberedProfileIdFlow = MutableStateFlow(sessionPrefs.getLastProfileId(currentUserId))
    private val errorFlow = MutableStateFlow<String?>(null)
    private val workingFlow = MutableStateFlow(false)

    private val profilesStream: StateFlow<ProfilesLoadState> = repository.observeProfiles(currentUserId)
        .map<List<UserProfileDoc>, ProfilesLoadState> { ProfilesLoadState.Ready(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(ProfilesLoadState.Error(rootError.localizedMessage ?: "Greška pri učitavanju profila."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ProfilesLoadState.Loading
        )

    val uiState: StateFlow<ProfileGateUiState> = combine(
        profilesStream,
        activeProfileIdFlow,
        rememberedProfileIdFlow,
        errorFlow,
        workingFlow
    ) { loadState, activeId, rememberedId, err, working ->
        val profiles = (loadState as? ProfilesLoadState.Ready)?.profiles.orEmpty()
        val activeProfile = profiles.firstOrNull { it.id == activeId }
        val validRememberedId = rememberedId?.takeIf { id -> profiles.any { it.id == id } }
        val quickEnabled = validRememberedId != null && sessionPrefs.isAutoQuickLoginEnabled(currentUserId, validRememberedId)
        ProfileGateUiState(
            loadState = loadState,
            activeProfile = activeProfile,
            rememberedProfileId = validRememberedId,
            isQuickLoginEnabledForRemembered = quickEnabled,
            errorMessage = err,
            isWorking = working
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ProfileGateUiState()
    )

    fun clearError() {
        errorFlow.value = null
    }

    fun unlockProfileWithPassword(profile: UserProfileDoc, password: String, enableQuickLogin: Boolean) {
        if (PasswordHashUtil.verifyPassword(password, profile.passwordSalt, profile.passwordHash)) {
            sessionPrefs.setLastProfileId(currentUserId, profile.id)
            sessionPrefs.setAutoQuickLoginEnabled(currentUserId, profile.id, enableQuickLogin)
            rememberedProfileIdFlow.value = profile.id
            activeProfileIdFlow.value = profile.id
            errorFlow.value = null
        } else {
            errorFlow.value = "Pogrešna lozinka za profil ${profile.name}."
        }
    }

    fun quickUnlockRemembered(profile: UserProfileDoc) {
        if (sessionPrefs.isAutoQuickLoginEnabled(currentUserId, profile.id)) {
            activeProfileIdFlow.value = profile.id
            errorFlow.value = null
        }
    }

    fun switchProfile() {
        activeProfileIdFlow.value = null
        errorFlow.value = null
    }

    fun createProfile(
        name: String,
        password: String,
        avatarColorHex: String,
        avatarUri: String,
        autoEnter: Boolean = true
    ) {
        viewModelScope.launch {
            workingFlow.value = true
            val res = repository.createProfile(currentUserId, name, password, avatarColorHex, avatarUri)
            workingFlow.value = false
            res.onSuccess { newId ->
                sessionPrefs.setLastProfileId(currentUserId, newId)
                sessionPrefs.setAutoQuickLoginEnabled(currentUserId, newId, true)
                rememberedProfileIdFlow.value = newId
                if (autoEnter) activeProfileIdFlow.value = newId
                errorFlow.value = null
            }.onFailure {
                errorFlow.value = it.localizedMessage ?: "Kreiranje profila nije uspelo."
            }
        }
    }

    fun updateProfile(
        profileId: String,
        name: String,
        newPassword: String?,
        avatarColorHex: String,
        avatarUri: String
    ) {
        viewModelScope.launch {
            workingFlow.value = true
            val res = repository.updateProfile(currentUserId, profileId, name, newPassword, avatarColorHex, avatarUri)
            workingFlow.value = false
            res.onSuccess {
                errorFlow.value = null
            }.onFailure {
                errorFlow.value = it.localizedMessage ?: "Izmena profila nije uspela."
            }
        }
    }

    fun deleteProfile(profileId: String) {
        viewModelScope.launch {
            workingFlow.value = true
            val res = repository.deleteProfile(currentUserId, profileId)
            workingFlow.value = false
            res.onSuccess {
                if (activeProfileIdFlow.value == profileId) {
                    activeProfileIdFlow.value = null
                }
                if (rememberedProfileIdFlow.value == profileId) {
                    sessionPrefs.setLastProfileId(currentUserId, null)
                    rememberedProfileIdFlow.value = null
                }
                errorFlow.value = null
            }.onFailure {
                errorFlow.value = it.localizedMessage ?: "Brisanje profila nije uspelo."
            }
        }
    }
}
