package com.club.archery.mobile.features.classes.data

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface ClassApiService {

    @GET("classes")
    suspend fun listClasses(): List<ClassSessionSummary>

    @POST("classes")
    suspend fun createClassSession(@Body request: CreateClassSessionRequest): ClassSessionSummary

    @POST("classes/{classId}/enrollments")
    suspend fun enrollInClass(@Path("classId") classId: Long): ClassEnrollmentResponse

    @GET("classes/pending-enrollments")
    suspend fun getPendingEnrollments(): List<PendingClassEnrollment>

    @POST("classes/{classId}/enrollments/{enrollmentId}/confirm")
    suspend fun confirmEnrollment(
        @Path("classId") classId: Long,
        @Path("enrollmentId") enrollmentId: Long
    ): ClassEnrollmentResponse

    @POST("classes/{classId}/enrollments/{enrollmentId}/reject")
    suspend fun rejectEnrollment(
        @Path("classId") classId: Long,
        @Path("enrollmentId") enrollmentId: Long
    ): ClassEnrollmentResponse
}
