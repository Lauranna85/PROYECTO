package com.club.archery.mobile.features.auth.data

import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import java.io.IOException

class AuthRepository(
    private val authApiService: AuthApiService,
    private val memberApiService: MemberApiService,
    private val sessionStorage: SessionStorage
) {

    private val gson = Gson()
    private val sessionRefreshMutex = Mutex()
    private val persistedTokens = sessionStorage.readTokens()

    private val _sessionState = MutableStateFlow(
        AuthSessionState(
            isAuthenticated = persistedTokens != null,
            isBootstrapping = persistedTokens != null,
            tokens = persistedTokens
        )
    )
    val sessionState: StateFlow<AuthSessionState> = _sessionState.asStateFlow()

    suspend fun bootstrapSession() {
        val tokens = sessionStorage.readTokens()

        if (tokens == null) {
            _sessionState.value = AuthSessionState()
            return
        }

        _sessionState.value = AuthSessionState(
            isAuthenticated = true,
            isBootstrapping = true,
            tokens = tokens
        )

        runCatching {
            executeAuthorizedRequest {
                loadMemberProfileFromBackend()
            }
        }.onSuccess { memberProfile ->
            syncAuthenticatedProfile(memberProfile)
        }.onFailure {
            if (!_sessionState.value.isAuthenticated) {
                return
            }

            _sessionState.value = AuthSessionState(
                isAuthenticated = true,
                isBootstrapping = false,
                tokens = sessionStorage.readTokens()
            )
        }
    }

    suspend fun login(email: String, password: String) {
        val response = mapExceptionToDomain {
            authApiService.login(LoginRequest(email = email, password = password))
        }

        val tokens = response.toTokens()
        sessionStorage.saveTokens(tokens)
        syncTokens(tokens)

        try {
            val memberProfile = executeAuthorizedRequest {
                loadMemberProfileFromBackend()
            }
            syncAuthenticatedProfile(memberProfile)
        } catch (exception: Throwable) {
            if (!_sessionState.value.isAuthenticated) {
                clearLocalSession()
                throw AppException("No se pudo validar la sesión con el servidor. Inténtalo de nuevo.", exception)
            }
            throw mapException(exception)
        }
    }

    suspend fun register(request: RegisterMemberRequest): RegistrationResult {
        return try {
            authApiService.register(request).toDomain()
        } catch (exception: Throwable) {
            throw mapRegistrationException(exception)
        }
    }

    suspend fun loadCurrentMemberProfile(): MemberProfile {
        val memberProfile = executeSessionBoundRequest("No se pudo cargar el perfil en este momento.") {
            loadMemberProfileFromBackend()
        }
        syncAuthenticatedProfile(memberProfile)
        return memberProfile
    }

    suspend fun updateCurrentMemberProfile(request: UpdateMemberProfileRequest): MemberProfile {
        val memberProfile = executeSessionBoundRequest("No se pudo guardar el perfil en este momento.") {
            memberApiService.updateCurrentMemberProfile(request).toDomain()
        }
        syncAuthenticatedProfile(memberProfile)
        return memberProfile
    }

    suspend fun logoutRemotely(): LogoutResult {
        val refreshToken = sessionStorage.readTokens()?.refreshToken

        if (refreshToken.isNullOrBlank()) {
            return LogoutResult()
        }

        return try {
            authApiService.logout(LogoutRequest(refreshToken = refreshToken))
            LogoutResult()
        } catch (exception: Throwable) {
            LogoutResult(
                warningMessage = when (exception) {
                    is IOException -> "La sesión se cerrará en este dispositivo, pero no pudimos avisar al servidor."
                    is HttpException -> "La sesión se cerrará en este dispositivo, pero el servidor no confirmó el cierre."
                    else -> "La sesión se cerrará en este dispositivo, pero ocurrió un problema al cerrar la sesión remota."
                }
            )
        }
    }

    suspend fun <T> executeAuthorizedRequest(block: suspend () -> T): T {
        val attemptedAccessToken = sessionStorage.readTokens()?.accessToken

        try {
            return block()
        } catch (exception: Throwable) {
            if (exception is HttpException) {
                if (exception.code() == 401) {
                    val refreshed = tryRefreshSession(attemptedAccessToken)
                    if (refreshed) {
                        return try {
                            block()
                        } catch (retryException: Throwable) {
                            if (retryException is HttpException && retryException.code() in listOf(401, 403)) {
                                clearLocalSession()
                                throw AppException("Tu sesión ya no es válida. Vuelve a iniciar sesión.", retryException)
                            }

                            throw retryException
                        }
                    }

                    clearLocalSession()
                    throw AppException("Tu sesión ya no es válida. Vuelve a iniciar sesión.", exception)
                }

                if (exception.code() == 403) {
                    clearLocalSession()
                    throw AppException("Tu sesión ya no es válida. Vuelve a iniciar sesión.", exception)
                }
            }

            throw exception
        }
    }

    suspend fun <T> executeSessionBoundRequest(fallbackMessage: String, block: suspend () -> T): T {
        try {
            return executeAuthorizedRequest(block)
        } catch (exception: Throwable) {
            throw mapApiException(exception, fallbackMessage)
        }
    }

    private suspend fun loadMemberProfileFromBackend(): MemberProfile =
        memberApiService.getCurrentMemberProfile().toDomain()

    fun clearLocalSession() {
        sessionStorage.clear()
        _sessionState.value = AuthSessionState()
    }

    private suspend fun tryRefreshSession(previousAccessToken: String?): Boolean = sessionRefreshMutex.withLock {
        val currentTokens = sessionStorage.readTokens() ?: return false

        if (!previousAccessToken.isNullOrBlank() && currentTokens.accessToken != previousAccessToken) {
            syncTokens(currentTokens)
            return true
        }

        return try {
            val refreshedTokens = authApiService.refresh(
                RefreshTokenRequest(refreshToken = currentTokens.refreshToken)
            ).toTokens()

            sessionStorage.saveTokens(refreshedTokens)
            syncTokens(refreshedTokens)
            true
        } catch (exception: Throwable) {
            if (exception is HttpException && exception.code() in listOf(401, 403)) {
                clearLocalSession()
                return false
            }

            throw when (exception) {
                is IOException -> AppException("No se pudo renovar la sesión. Comprueba la conexión e inténtalo de nuevo.", exception)
                is HttpException -> AppException(
                    parseApiErrorMessage(
                        exception = exception,
                        defaultMessage = "No se pudo renovar la sesión en este momento.",
                        handleAuthStatusCodes = false
                    ),
                    exception
                )
                is AppException -> exception
                else -> AppException("Ocurrió un problema inesperado al renovar la sesión.", exception)
            }
        }
    }

    private fun syncAuthenticatedProfile(memberProfile: MemberProfile, explicitTokens: AuthTokens? = null) {
        val tokens = explicitTokens ?: _sessionState.value.tokens ?: sessionStorage.readTokens()

        if (tokens == null) {
            _sessionState.value = _sessionState.value.copy(
                isBootstrapping = false,
                memberProfile = memberProfile
            )
            return
        }

        _sessionState.value = AuthSessionState(
            isAuthenticated = true,
            isBootstrapping = false,
            tokens = tokens,
            memberProfile = memberProfile
        )
    }

    private fun syncTokens(tokens: AuthTokens) {
        _sessionState.value = _sessionState.value.copy(
            isAuthenticated = true,
            isBootstrapping = false,
            tokens = tokens
        )
    }

    private fun AuthResponseDto.toTokens(): AuthTokens {
        val expiresAtEpochMillis = System.currentTimeMillis() + (expiresIn * 1000)
        return AuthTokens(
            accessToken = accessToken,
            refreshToken = refreshToken,
            tokenType = tokenType,
            expiresIn = expiresIn,
            accountStatus = accountStatus,
            expiresAtEpochMillis = expiresAtEpochMillis
        )
    }

    private fun MemberProfileDto.toDomain(): MemberProfile = MemberProfile(
        id = id,
        firstName = firstName,
        lastName = lastName,
        email = email,
        phone = phone,
        birthDate = birthDate,
        dni = dni,
        licenseNumber = licenseNumber,
        licenseExpiryDate = licenseExpiryDate,
        memberType = memberType,
        accountStatus = accountStatus,
        bowType = bowType,
        bowCategory = bowCategory,
        competitionCategory = competitionCategory,
        roles = roles
    )

    private fun RegistrationResponseDto.toDomain(): RegistrationResult = RegistrationResult(
        memberId = memberId,
        email = email,
        accountStatus = accountStatus,
        memberType = memberType,
        roles = roles,
        message = message
    )

    private suspend fun <T> mapExceptionToDomain(block: suspend () -> T): T {
        try {
            return block()
        } catch (exception: Throwable) {
            throw mapException(exception)
        }
    }

    private fun mapException(exception: Throwable): Throwable = mapApiException(
        exception = exception,
        fallbackMessage = "No se pudo completar la autenticación.",
        handleAuthStatusCodes = true
    )

    private fun mapRegistrationException(exception: Throwable): Throwable = when (exception) {
        is AppException -> exception
        is IOException -> AppException("No se pudo enviar el registro. Comprueba la conexión de red y la URL del servidor.")
        is HttpException -> AppException(parseRegistrationErrorMessage(exception), exception)
        else -> AppException("Ocurrió un problema inesperado al enviar el registro. Inténtalo de nuevo.", exception)
    }

    private fun mapApiException(
        exception: Throwable,
        fallbackMessage: String,
        handleAuthStatusCodes: Boolean = false
    ): Throwable = when (exception) {
        is AppException -> exception
        is IOException -> AppException("No se pudo conectar con el servidor. Comprueba la conexión de red y la URL del servidor.")
        is HttpException -> AppException(
            parseApiErrorMessage(
                exception = exception,
                defaultMessage = fallbackMessage,
                handleAuthStatusCodes = handleAuthStatusCodes
            ),
            exception
        )
        else -> AppException("Ocurrió un problema inesperado. Inténtalo de nuevo.", exception)
    }

    private fun parseApiErrorMessage(
        exception: HttpException,
        defaultMessage: String,
        handleAuthStatusCodes: Boolean
    ): String {
        val fallback = when {
            handleAuthStatusCodes && exception.code() == 401 -> "El correo electrónico o la contraseña no son válidos."
            handleAuthStatusCodes && exception.code() == 403 -> "Tu cuenta aún no está habilitada para iniciar sesión."
            else -> defaultMessage
        }

        val apiError = parseApiErrorResponse(exception)
        if (apiError == null) {
            return fallback
        }

        return apiError.message?.takeIf { it.isNotBlank() } ?: fallback
    }

    private fun parseRegistrationErrorMessage(exception: HttpException): String {
        val apiError = parseApiErrorResponse(exception)
        val message = apiError?.message?.takeIf { it.isNotBlank() }
        if (message != null) {
            return message
        }

        return when {
            exception.code() >= 500 -> "No se puede enviar el registro en este momento. Inténtalo más tarde."
            apiError?.code == "DUPLICATE_EMAIL" -> "Ya existe una cuenta con ese correo electrónico."
            apiError?.code == "DUPLICATE_DNI" -> "Ya existe una cuenta con ese DNI."
            apiError?.code == "VALIDATION_ERROR" -> "Revisa los datos obligatorios del registro e inténtalo de nuevo."
            else -> "No se pudo completar el registro. Revisa los datos enviados e inténtalo de nuevo."
        }
    }

    private fun parseApiErrorResponse(exception: HttpException): ApiErrorResponse? {
        val errorBody = exception.response()?.errorBody()?.string().orEmpty()
        if (errorBody.isBlank()) {
            return null
        }

        return runCatching {
            gson.fromJson(errorBody, ApiErrorResponse::class.java)
        }.getOrNull()
    }
}

class AppException(
    override val message: String,
    override val cause: Throwable? = null
) : RuntimeException(message, cause)
