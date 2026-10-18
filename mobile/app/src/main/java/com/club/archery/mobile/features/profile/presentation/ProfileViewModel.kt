package com.club.archery.mobile.features.profile.presentation

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.club.archery.mobile.features.auth.data.AppException
import com.club.archery.mobile.features.auth.data.AuthRepository
import com.club.archery.mobile.features.auth.data.MemberProfile
import com.club.archery.mobile.features.auth.data.UpdateMemberProfileRequest
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableLiveData(ProfileUiState(isLoading = true))
    val uiState: LiveData<ProfileUiState> = _uiState

    init {
        loadProfile()
    }

    fun loadProfile() {
        val currentProfile = _uiState.value?.memberProfile
        _uiState.value = (_uiState.value ?: ProfileUiState()).copy(
            isLoading = true,
            loadErrorMessage = null,
            saveErrorMessage = null,
            successMessage = null,
            memberProfile = currentProfile
        )

        viewModelScope.launch {
            runCatching {
                authRepository.loadCurrentMemberProfile()
            }.onSuccess { memberProfile ->
                _uiState.value = ProfileUiState(memberProfile = memberProfile)
            }.onFailure { throwable ->
                _uiState.value = (_uiState.value ?: ProfileUiState()).copy(
                    isLoading = false,
                    loadErrorMessage = (throwable as? AppException)?.message
                        ?: "No se pudo cargar el perfil en este momento."
                )
            }
        }
    }

    fun saveProfile(request: UpdateMemberProfileRequest) {
        val currentProfile = _uiState.value?.memberProfile
        _uiState.value = (_uiState.value ?: ProfileUiState()).copy(
            isSaving = true,
            loadErrorMessage = null,
            saveErrorMessage = null,
            successMessage = null,
            memberProfile = currentProfile
        )

        viewModelScope.launch {
            runCatching {
                authRepository.updateCurrentMemberProfile(request)
            }.onSuccess { memberProfile ->
                _uiState.value = ProfileUiState(
                    memberProfile = memberProfile,
                    successMessage = "El perfil se actualizó correctamente."
                )
            }.onFailure { throwable ->
                _uiState.value = (_uiState.value ?: ProfileUiState()).copy(
                    isSaving = false,
                    saveErrorMessage = (throwable as? AppException)?.message
                        ?: "No se pudo guardar el perfil en este momento.",
                    memberProfile = currentProfile
                )
            }
        }
    }

    fun startLogout() {
        val currentProfile = _uiState.value?.memberProfile
        _uiState.value = (_uiState.value ?: ProfileUiState()).copy(
            isLoggingOut = true,
            loadErrorMessage = null,
            saveErrorMessage = null,
            successMessage = null,
            memberProfile = currentProfile
        )

        viewModelScope.launch {
            val result = authRepository.logoutRemotely()
            _uiState.value = (_uiState.value ?: ProfileUiState()).copy(
                isLoggingOut = false,
                memberProfile = currentProfile,
                logoutWarningMessage = result.warningMessage,
                shouldClearLocalSession = true
            )
        }
    }

    fun finalizeLogoutLocally() {
        authRepository.clearLocalSession()
        _uiState.value = (_uiState.value ?: ProfileUiState()).copy(
            shouldClearLocalSession = false,
            logoutWarningMessage = null
        )
    }
}

data class ProfileUiState(
    val memberProfile: MemberProfile? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isLoggingOut: Boolean = false,
    val loadErrorMessage: String? = null,
    val saveErrorMessage: String? = null,
    val successMessage: String? = null,
    val logoutWarningMessage: String? = null,
    val shouldClearLocalSession: Boolean = false
)
