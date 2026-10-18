package com.club.archery.mobile.features.reservations.data

enum class ReservationTimeSlot {
    MORNING,
    AFTERNOON
}

data class ReservationAvailability(
    val reservationDate: String,
    val timeSlot: ReservationTimeSlot,
    val totalTargets: Int,
    val reservedCount: Int,
    val availableCount: Int,
    val hasCapacity: Boolean
)

data class CreateReservationRequest(
    val reservationDate: String,
    val timeSlot: ReservationTimeSlot,
    val notes: String?
)

data class ReservationResponse(
    val reservationId: Long,
    val memberId: Long,
    val targetId: Long,
    val targetCode: String,
    val reservationDate: String,
    val timeSlot: ReservationTimeSlot,
    val status: String,
    val requestType: String,
    val approvedByMonitorId: Long?,
    val approvedAt: String?,
    val notes: String?,
    val createdAt: String,
    val updatedAt: String
)
