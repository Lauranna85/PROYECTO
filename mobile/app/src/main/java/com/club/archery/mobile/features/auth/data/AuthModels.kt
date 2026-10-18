package com.club.archery.mobile.features.auth.data

data class LoginRequest(
    val email: String,
    val password: String
)

data class RegisterMemberRequest(
    val firstName: String,
    val lastName: String,
    val email: String,
    val password: String,
    val phone: String,
    val birthDate: String,
    val dni: String,
    val licenseNumber: String,
    val licenseExpiryDate: String,
    val memberType: String,
    val bowType: String?,
    val bowCategory: String?,
    val competitionCategory: String?
)

data class RefreshTokenRequest(
    val refreshToken: String
)

data class LogoutRequest(
    val refreshToken: String
)

data class AuthResponseDto(
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String,
    val expiresIn: Long,
    val accountStatus: String,
    val message: String
)

data class RegistrationResponseDto(
    val memberId: Long,
    val email: String,
    val accountStatus: String,
    val memberType: String,
    val roles: List<String>,
    val message: String
)

data class MemberProfileDto(
    val id: Long,
    val firstName: String,
    val lastName: String,
    val email: String,
    val phone: String?,
    val birthDate: String?,
    val dni: String?,
    val licenseNumber: String?,
    val licenseExpiryDate: String?,
    val accountStatus: String,
    val memberType: String,
    val bowType: String?,
    val bowCategory: String?,
    val competitionCategory: String?,
    val roles: List<String>
)

data class UpdateMemberProfileRequest(
    val firstName: String,
    val lastName: String,
    val phone: String,
    val bowType: String?,
    val bowCategory: String?,
    val competitionCategory: String?
)

data class AuthTokens(
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String,
    val expiresIn: Long,
    val accountStatus: String,
    val expiresAtEpochMillis: Long
)

data class MemberProfile(
    val id: Long,
    val firstName: String,
    val lastName: String,
    val email: String,
    val phone: String?,
    val birthDate: String?,
    val dni: String?,
    val licenseNumber: String?,
    val licenseExpiryDate: String?,
    val memberType: String,
    val accountStatus: String,
    val bowType: String?,
    val bowCategory: String?,
    val competitionCategory: String?,
    val roles: List<String>
) {
    val fullName: String = "$firstName $lastName"
}

data class AuthSessionState(
    val isAuthenticated: Boolean = false,
    val isBootstrapping: Boolean = false,
    val tokens: AuthTokens? = null,
    val memberProfile: MemberProfile? = null
)

data class ApiErrorResponse(
    val timestamp: String? = null,
    val status: Int? = null,
    val code: String? = null,
    val message: String? = null,
    val path: String? = null
)

data class LogoutResult(
    val warningMessage: String? = null
)

data class RegistrationResult(
    val memberId: Long,
    val email: String,
    val accountStatus: String,
    val memberType: String,
    val roles: List<String>,
    val message: String
)
