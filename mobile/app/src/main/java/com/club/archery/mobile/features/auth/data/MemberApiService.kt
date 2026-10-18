package com.club.archery.mobile.features.auth.data

import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Body

interface MemberApiService {

    @GET("members/me")
    suspend fun getCurrentMemberProfile(): MemberProfileDto

    @PUT("members/me")
    suspend fun updateCurrentMemberProfile(@Body request: UpdateMemberProfileRequest): MemberProfileDto
}
