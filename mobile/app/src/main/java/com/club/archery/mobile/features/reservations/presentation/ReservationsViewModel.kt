package com.club.archery.mobile.features.reservations.presentation

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.club.archery.mobile.features.auth.data.AppException
import com.club.archery.mobile.features.reservations.data.CreateReservationRequest
import com.club.archery.mobile.features.reservations.data.ReservationAvailability
import com.club.archery.mobile.features.reservations.data.ReservationRepository
import com.club.archery.mobile.features.reservations.data.ReservationResponse
import com.club.archery.mobile.features.reservations.data.ReservationTimeSlot
import kotlinx.coroutines.launch
import java.time.LocalDate

class ReservationsViewModel(
    private val reservationRepository: ReservationRepository
) : ViewModel() {

    private val _uiState = MutableLiveData(
        ReservationsUiState(selectedDate = LocalDate.now().toString())
    )
    val uiState: LiveData<ReservationsUiState> = _uiState

    fun onDateSelected(reservationDate: String) {
        val currentState = _uiState.value ?: return
        if (currentState.selectedDate == reservationDate) {
            return
        }

        _uiState.value = currentState.copy(
            selectedDate = reservationDate,
            availability = null,
            availabilityErrorMessage = null,
            submissionErrorMessage = null,
            successMessage = null
        )
    }

    fun onTimeSlotSelected(timeSlot: ReservationTimeSlot) {
        val currentState = _uiState.value ?: return
        if (currentState.selectedTimeSlot == timeSlot) {
            return
        }

        _uiState.value = currentState.copy(
            selectedTimeSlot = timeSlot,
            availability = null,
            availabilityErrorMessage = null,
            submissionErrorMessage = null,
            successMessage = null
        )
    }

    fun onNotesChanged(notes: String) {
        val currentState = _uiState.value ?: return
        if (currentState.notes == notes) {
            return
        }

        _uiState.value = currentState.copy(
            notes = notes,
            submissionErrorMessage = null,
            successMessage = null
        )
    }

    fun loadAvailability() {
        val currentState = _uiState.value ?: return
        _uiState.value = currentState.copy(
            isAvailabilityLoading = true,
            availabilityErrorMessage = null,
            submissionErrorMessage = null,
            successMessage = null
        )

        viewModelScope.launch {
            val selectionDate = currentState.selectedDate
            val selectionTimeSlot = currentState.selectedTimeSlot

            runCatching {
                reservationRepository.loadAvailability(selectionDate, selectionTimeSlot)
            }.onSuccess { availabilityEntries ->
                val latestState = _uiState.value ?: ReservationsUiState(selectedDate = selectionDate)
                if (latestState.selectedDate != selectionDate || latestState.selectedTimeSlot != selectionTimeSlot) {
                    return@onSuccess
                }

                _uiState.value = latestState.copy(
                    isAvailabilityLoading = false,
                    availability = availabilityEntries.firstOrNull { it.timeSlot == selectionTimeSlot }
                        ?: availabilityEntries.firstOrNull(),
                    availabilityErrorMessage = null
                )
            }.onFailure { throwable ->
                val message = (throwable as? AppException)?.message
                    ?: "No se puede cargar la disponibilidad de reservas en este momento."

                val latestState = _uiState.value ?: ReservationsUiState(selectedDate = selectionDate)
                if (latestState.selectedDate != selectionDate || latestState.selectedTimeSlot != selectionTimeSlot) {
                    return@onFailure
                }

                _uiState.value = latestState.copy(
                    isAvailabilityLoading = false,
                    availability = null,
                    availabilityErrorMessage = message
                )
            }
        }
    }

    fun submitReservation() {
        val currentState = _uiState.value ?: return

        if (currentState.availability?.hasCapacity != true) {
            _uiState.value = currentState.copy(
                submissionErrorMessage = "No hay plazas disponibles para la fecha y franja seleccionadas.",
                successMessage = null
            )
            return
        }

        _uiState.value = currentState.copy(
            isSubmitting = true,
            submissionErrorMessage = null,
            successMessage = null
        )

        viewModelScope.launch {
            val request = CreateReservationRequest(
                reservationDate = currentState.selectedDate,
                timeSlot = currentState.selectedTimeSlot,
                notes = currentState.notes.trim().takeIf { it.isNotBlank() }
            )

            runCatching {
                reservationRepository.createReservation(request)
            }.onSuccess { reservation ->
                val successMessage = if (reservation.status == "PENDING") {
                    "La solicitud de reserva se envió correctamente y quedó pendiente de revisión."
                } else {
                    "La reserva se creó correctamente y ya está aprobada."
                }

                _uiState.value = (_uiState.value ?: currentState).copy(
                    isSubmitting = false,
                    notes = "",
                    latestReservation = reservation,
                    submissionErrorMessage = null,
                    successMessage = successMessage
                )
                refreshAvailabilitySnapshot(reservation)
            }.onFailure { throwable ->
                _uiState.value = (_uiState.value ?: currentState).copy(
                    isSubmitting = false,
                    submissionErrorMessage = (throwable as? AppException)?.message
                        ?: "No se puede crear la reserva en este momento.",
                    successMessage = null
                )
            }
        }
    }

    private fun refreshAvailabilitySnapshot(reservation: ReservationResponse) {
        val currentState = _uiState.value ?: return
        _uiState.value = currentState.copy(isAvailabilityLoading = true, availabilityErrorMessage = null)

        viewModelScope.launch {
            runCatching {
                reservationRepository.loadAvailability(reservation.reservationDate, reservation.timeSlot)
            }.onSuccess { availabilityEntries ->
                val latestState = _uiState.value ?: return@onSuccess
                if (latestState.selectedDate != reservation.reservationDate || latestState.selectedTimeSlot != reservation.timeSlot) {
                    _uiState.value = latestState.copy(isAvailabilityLoading = false)
                    return@onSuccess
                }

                _uiState.value = latestState.copy(
                    isAvailabilityLoading = false,
                    availability = availabilityEntries.firstOrNull { it.timeSlot == reservation.timeSlot }
                        ?: availabilityEntries.firstOrNull(),
                    availabilityErrorMessage = null
                )
            }.onFailure { throwable ->
                val latestState = _uiState.value ?: return@onFailure
                _uiState.value = latestState.copy(
                    isAvailabilityLoading = false,
                    availabilityErrorMessage = (throwable as? AppException)?.message
                        ?: "No se puede cargar la disponibilidad de reservas en este momento."
                )
            }
        }
    }
}

data class ReservationsUiState(
    val selectedDate: String,
    val selectedTimeSlot: ReservationTimeSlot = ReservationTimeSlot.MORNING,
    val notes: String = "",
    val isAvailabilityLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val availability: ReservationAvailability? = null,
    val latestReservation: ReservationResponse? = null,
    val availabilityErrorMessage: String? = null,
    val submissionErrorMessage: String? = null,
    val successMessage: String? = null
)
