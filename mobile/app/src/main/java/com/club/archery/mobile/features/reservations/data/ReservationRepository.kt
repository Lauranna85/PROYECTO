package com.club.archery.mobile.features.reservations.data

import com.club.archery.mobile.features.auth.data.AuthRepository

class ReservationRepository(
    private val reservationApiService: ReservationApiService,
    private val authRepository: AuthRepository
) {

    suspend fun loadAvailability(
        reservationDate: String,
        timeSlot: ReservationTimeSlot
    ): List<ReservationAvailability> = authRepository.executeSessionBoundRequest(
        fallbackMessage = "No se puede cargar la disponibilidad de reservas en este momento."
    ) {
        reservationApiService.getAvailability(reservationDate = reservationDate, timeSlot = timeSlot)
    }

    suspend fun createReservation(request: CreateReservationRequest): ReservationResponse = authRepository.executeSessionBoundRequest(
        fallbackMessage = "No se puede crear la reserva en este momento."
    ) {
        reservationApiService.createReservation(request)
    }
}
