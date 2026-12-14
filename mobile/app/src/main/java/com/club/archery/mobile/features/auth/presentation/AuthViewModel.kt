package com.club.archery.mobile.features.auth.presentation

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.club.archery.mobile.features.auth.data.AppException
import com.club.archery.mobile.features.auth.data.AuthRepository
import com.club.archery.mobile.features.auth.data.RegisterMemberRequest
import com.club.archery.mobile.features.auth.data.RegistrationResult
import com.club.archery.mobile.shared.catalog.MemberOptionCatalog
import kotlinx.coroutines.launch
import java.time.LocalDate

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableLiveData(AuthUiState())
    val uiState: LiveData<AuthUiState> = _uiState

    fun onEmailChanged(email: String) {
        _uiState.value = _uiState.value?.copy(email = email, errorMessage = null)
    }

    fun onPasswordChanged(password: String) {
        _uiState.value = _uiState.value?.copy(password = password, errorMessage = null)
    }

    fun showLogin() {
        _uiState.value = (_uiState.value ?: AuthUiState()).copy(
            mode = AuthMode.LOGIN,
            errorMessage = null,
            registrationErrorMessage = null
        )
    }

    fun showRegister() {
        _uiState.value = (_uiState.value ?: AuthUiState()).copy(
            mode = AuthMode.REGISTER,
            errorMessage = null,
            registrationErrorMessage = null,
            registrationSuccess = null
        )
    }

    fun onRegistrationFirstNameChanged(value: String) = updateRegistrationForm { copy(firstName = value) }

    fun onRegistrationLastNameChanged(value: String) = updateRegistrationForm { copy(lastName = value) }

    fun onRegistrationEmailChanged(value: String) = updateRegistrationForm { copy(email = value) }

    fun onRegistrationPasswordChanged(value: String) = updateRegistrationForm { copy(password = value) }

    fun onRegistrationPhoneChanged(value: String) = updateRegistrationForm { copy(phone = value) }

    fun onRegistrationBirthDateChanged(value: String) = updateRegistrationForm { copy(birthDate = value) }

    fun onRegistrationDniChanged(value: String) = updateRegistrationForm { copy(dni = value) }

    fun onRegistrationLicenseNumberChanged(value: String) = updateRegistrationForm { copy(licenseNumber = value) }

    fun onRegistrationLicenseExpiryDateChanged(value: String) = updateRegistrationForm { copy(licenseExpiryDate = value) }

    fun onRegistrationMemberTypeChanged(value: String) {
        updateRegistrationForm {
            copy(
                memberType = value,
                competitionCategory = if (value == MEMBER_TYPE_STUDENT) competitionCategory else ""
            )
        }
    }

    fun onRegistrationBowTypeChanged(value: String) = updateRegistrationForm {
        copy(
            bowType = value,
            bowCategory = MemberOptionCatalog.normalizeBowCategory(value, bowCategory)
        )
    }

    fun onRegistrationBowCategoryChanged(value: String) = updateRegistrationForm {
        copy(bowCategory = MemberOptionCatalog.normalizeBowCategory(bowType, value))
    }

    fun onRegistrationCompetitionCategoryChanged(value: String) = updateRegistrationForm { copy(competitionCategory = value) }

    fun submitLogin() {
        val currentState = _uiState.value ?: AuthUiState()
        val email = currentState.email.trim()
        val password = currentState.password

        if (email.isBlank() || password.isBlank()) {
            _uiState.value = currentState.copy(
                email = email,
                errorMessage = "Introduce tu correo electrónico y tu contraseña para continuar."
            )
            return
        }

        _uiState.value = currentState.copy(email = email, isSubmitting = true, errorMessage = null)

        viewModelScope.launch {
            runCatching {
                authRepository.login(email = email, password = password)
            }.onSuccess {
                _uiState.value = (_uiState.value ?: AuthUiState()).copy(isSubmitting = false, errorMessage = null)
            }.onFailure { throwable ->
                val message = (throwable as? AppException)?.message
                    ?: "No se pudo iniciar sesión. Inténtalo de nuevo."

                _uiState.value = (_uiState.value ?: AuthUiState()).copy(
                    isSubmitting = false,
                    errorMessage = message
                )
            }
        }
    }

    fun submitRegistration(request: RegisterMemberRequest) {
        val currentState = _uiState.value ?: AuthUiState()
        _uiState.value = currentState.copy(
            isRegistrationSubmitting = true,
            registrationErrorMessage = null
        )

        viewModelScope.launch {
            runCatching {
                authRepository.register(request)
            }.onSuccess { result ->
                _uiState.value = (_uiState.value ?: AuthUiState()).copy(
                    mode = AuthMode.REGISTER,
                    registrationForm = RegistrationFormState(),
                    isRegistrationSubmitting = false,
                    registrationErrorMessage = null,
                    registrationSuccess = result.toUiModel()
                )
            }.onFailure { throwable ->
                val message = (throwable as? AppException)?.message
                    ?: "No se pudo completar el registro. Inténtalo de nuevo."

                _uiState.value = (_uiState.value ?: AuthUiState()).copy(
                    mode = AuthMode.REGISTER,
                    isRegistrationSubmitting = false,
                    registrationErrorMessage = message
                )
            }
        }
    }

    private fun updateRegistrationForm(update: RegistrationFormState.() -> RegistrationFormState) {
        val currentState = _uiState.value ?: AuthUiState()
        _uiState.value = currentState.copy(
            registrationForm = currentState.registrationForm.update(),
            registrationErrorMessage = null,
            registrationSuccess = null
        )
    }

    private fun RegistrationResult.toUiModel(): RegistrationSuccessUiModel = RegistrationSuccessUiModel(
        email = email,
        accountStatus = accountStatus,
        memberType = memberType,
        message = message
    )

    companion object {
        const val MEMBER_TYPE_STUDENT = "STUDENT"
    }
}

data class AuthUiState(
    val mode: AuthMode = AuthMode.LOGIN,
    val email: String = "",
    val password: String = "",
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val registrationForm: RegistrationFormState = RegistrationFormState(),
    val isRegistrationSubmitting: Boolean = false,
    val registrationErrorMessage: String? = null,
    val registrationSuccess: RegistrationSuccessUiModel? = null
)

enum class AuthMode {
    LOGIN,
    REGISTER
}

data class RegistrationFormState(
    val firstName: String = "",
    val lastName: String = "",
    val email: String = "",
    val password: String = "",
    val phone: String = "",
    val birthDate: String = "",
    val dni: String = "",
    val licenseNumber: String = "",
    val licenseExpiryDate: String = "",
    val memberType: String = "",
    val bowType: String = "",
    val bowCategory: String = "",
    val competitionCategory: String = ""
) {
    val shouldShowCompetitionCategory: Boolean = memberType == AuthViewModel.MEMBER_TYPE_STUDENT
    val shouldShowBowCategoryChoice: Boolean = MemberOptionCatalog.shouldShowBowCategoryChoice(bowType)
    val isBirthDateInPast: Boolean = birthDate.isBlank() || runCatching {
        LocalDate.parse(birthDate).isBefore(LocalDate.now())
    }.getOrDefault(false)
}

data class RegistrationSuccessUiModel(
    val email: String,
    val accountStatus: String,
    val memberType: String,
    val message: String
)
