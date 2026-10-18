package com.club.archery.mobile.features.reservations.data

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface ReservationApiService {

    @GET("reservations/availability")
    suspend fun getAvailability(
        @Query("date") reservationDate: String,
        @Query("timeSlot") timeSlot: ReservationTimeSlot
    ): List<ReservationAvailability>

    @POST("reservations")
    suspend fun createReservation(
        @Body request: CreateReservationRequest
    ): ReservationResponse
}
