package com.club.archery.mobile.features.auth.data

import retrofit2.http.Body
import retrofit2.http.POST

interface AuthApiService {

    @POST("auth/register")
    suspend fun register(@Body request: RegisterMemberRequest): RegistrationResponseDto

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): AuthResponseDto

    @POST("auth/refresh")
    suspend fun refresh(@Body request: RefreshTokenRequest): AuthResponseDto

    @POST("auth/logout")
    suspend fun logout(@Body request: LogoutRequest)
}
