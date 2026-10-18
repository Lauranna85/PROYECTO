package com.club.archery.mobile.features.reservations.presentation

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.fragment.app.viewModels
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import com.club.archery.mobile.ArcheryClubApplication
import com.club.archery.mobile.R
import com.club.archery.mobile.databinding.FragmentReservationsBinding
import com.club.archery.mobile.features.reservations.data.ReservationAvailability
import com.club.archery.mobile.features.reservations.data.ReservationResponse
import com.club.archery.mobile.features.reservations.data.ReservationTimeSlot
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

class ReservationsFragment : Fragment() {

    private var _binding: FragmentReservationsBinding? = null
    private val binding: FragmentReservationsBinding
        get() = checkNotNull(_binding)

    private val viewModel: ReservationsViewModel by viewModels {
        ReservationsViewModelFactory((requireActivity().application as ArcheryClubApplication).appContainer.reservationRepository)
    }

    private val slotOptions by lazy {
        listOf(
            ReservationSlotOption(ReservationTimeSlot.MORNING, getString(R.string.reservations_slot_morning)),
            ReservationSlotOption(ReservationTimeSlot.AFTERNOON, getString(R.string.reservations_slot_afternoon))
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentReservationsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupForm()
        observeViewModel()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupForm() {
        binding.timeSlotInput.setAdapter(
            ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, slotOptions.map { it.label })
        )

        binding.dateInput.setOnClickListener { openDatePicker() }
        binding.dateInput.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                openDatePicker()
            }
        }

        binding.timeSlotInput.setOnItemClickListener { _, _, position, _ ->
            viewModel.onTimeSlotSelected(slotOptions[position].value)
        }

        binding.notesInput.doAfterTextChanged { editable ->
            val notes = editable?.toString().orEmpty()
            if (notes != viewModel.uiState.value?.notes) {
                viewModel.onNotesChanged(notes)
            }
        }

        binding.loadAvailabilityButton.setOnClickListener {
            viewModel.loadAvailability()
        }

        binding.submitReservationButton.setOnClickListener {
            viewModel.submitReservation()
        }
    }

    private fun observeViewModel() {
        viewModel.uiState.observe(viewLifecycleOwner) { state ->
            val selectedDateLabel = formatDate(state.selectedDate)
            if (binding.dateInput.text?.toString() != selectedDateLabel) {
                binding.dateInput.setText(selectedDateLabel)
            }

            val selectedSlotLabel = slotOptions.firstOrNull { it.value == state.selectedTimeSlot }?.label.orEmpty()
            if (binding.timeSlotInput.text?.toString() != selectedSlotLabel) {
                binding.timeSlotInput.setText(selectedSlotLabel, false)
            }

            if (binding.notesInput.text?.toString() != state.notes) {
                binding.notesInput.setText(state.notes)
                binding.notesInput.setSelection(state.notes.length)
            }

            binding.availabilityLoading.visibility = if (state.isAvailabilityLoading) View.VISIBLE else View.GONE
            binding.availabilityErrorMessage.apply {
                text = state.availabilityErrorMessage
                visibility = if (state.availabilityErrorMessage.isNullOrBlank()) View.GONE else View.VISIBLE
            }
            binding.submissionErrorMessage.apply {
                text = state.submissionErrorMessage
                visibility = if (state.submissionErrorMessage.isNullOrBlank()) View.GONE else View.VISIBLE
            }
            binding.successMessage.apply {
                text = state.successMessage
                visibility = if (state.successMessage.isNullOrBlank()) View.GONE else View.VISIBLE
            }

            val isBusy = state.isAvailabilityLoading || state.isSubmitting
            binding.loadAvailabilityButton.isEnabled = !isBusy
            binding.submitReservationButton.isEnabled = !isBusy && state.availability?.hasCapacity == true
            binding.submitReservationButton.text = getString(
                if (state.isSubmitting) R.string.reservations_submit_loading_cta else R.string.reservations_submit_cta
            )
            binding.loadAvailabilityButton.text = getString(
                if (state.isAvailabilityLoading) R.string.reservations_load_loading_cta else R.string.reservations_load_cta
            )

            bindAvailability(state.availability)
            bindLatestReservation(state.latestReservation)
        }
    }

    private fun bindAvailability(availability: ReservationAvailability?) {
        if (availability == null) {
            binding.availabilityEmptyState.visibility = View.VISIBLE
            binding.availabilityContent.visibility = View.GONE
            return
        }

        binding.availabilityEmptyState.visibility = View.GONE
        binding.availabilityContent.visibility = View.VISIBLE
        binding.availabilityDateValue.text = formatDate(availability.reservationDate)
        binding.availabilitySlotValue.text = formatSlot(availability.timeSlot)
        binding.availabilityFreeValue.text = getString(R.string.reservations_availability_free_value, availability.availableCount)
        binding.availabilityReservedValue.text = getString(R.string.reservations_availability_reserved_value, availability.reservedCount)
        binding.availabilityCapacityTitle.text = getString(
            if (availability.hasCapacity) R.string.reservations_capacity_available_title else R.string.reservations_capacity_full_title
        )
        binding.availabilityCapacitySummary.text = getString(
            if (availability.hasCapacity) {
                R.string.reservations_capacity_available_summary
            } else {
                R.string.reservations_capacity_full_summary
            },
            availability.availableCount,
            availability.totalTargets
        )
        binding.availabilityCapacityCard.strokeColor = requireContext().getColor(
            if (availability.hasCapacity) android.R.color.holo_green_dark else android.R.color.holo_orange_dark
        )
    }

    private fun bindLatestReservation(reservation: ReservationResponse?) {
        if (reservation == null) {
            binding.latestReservationCard.visibility = View.GONE
            return
        }

        binding.latestReservationCard.visibility = View.VISIBLE
        binding.latestReservationIdValue.text = getString(R.string.reservations_latest_id_value, reservation.reservationId)
        binding.latestReservationTargetValue.text = getString(R.string.reservations_latest_target_value, reservation.targetCode)
        binding.latestReservationStatusValue.text = getString(R.string.reservations_latest_status_value, formatStatus(reservation.status))
        binding.latestReservationRequestTypeValue.text = getString(
            R.string.reservations_latest_request_type_value,
            formatRequestType(reservation.requestType)
        )
        binding.latestReservationDateValue.text = getString(R.string.reservations_latest_date_value, formatDate(reservation.reservationDate))
        binding.latestReservationSlotValue.text = getString(R.string.reservations_latest_slot_value, formatSlot(reservation.timeSlot))
        binding.latestReservationCreatedAtValue.text = getString(
            R.string.reservations_latest_created_at_value,
            formatDateTime(reservation.createdAt)
        )
        binding.latestReservationApprovedAtValue.text = reservation.approvedAt?.let(::formatDateTime)
            ?.let { approvedAt -> getString(R.string.reservations_latest_approved_at_value, approvedAt) }
            ?: getString(R.string.reservations_latest_approved_at_value, getString(R.string.reservations_not_approved))
        binding.latestReservationNotesValue.text = reservation.notes?.trim()?.takeIf { it.isNotBlank() }
            ?.let { notes -> getString(R.string.reservations_latest_notes_value, notes) }
            ?: getString(R.string.reservations_latest_notes_value, getString(R.string.reservations_no_notes))
    }

    private fun openDatePicker() {
        val selectedDate = viewModel.uiState.value?.selectedDate?.let(LocalDate::parse) ?: LocalDate.now()

        DatePickerDialog(
            requireContext(),
            { _, year, month, dayOfMonth ->
                viewModel.onDateSelected(LocalDate.of(year, month + 1, dayOfMonth).toString())
            },
            selectedDate.year,
            selectedDate.monthValue - 1,
            selectedDate.dayOfMonth
        ).apply {
            datePicker.minDate = System.currentTimeMillis() - 1000
        }.show()
    }

    private fun formatDate(value: String): String = runCatching {
        LocalDate.parse(value).format(
            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale("es", "ES"))
        )
    }.getOrElse { value }

    private fun formatDateTime(value: String): String = runCatching {
        OffsetDateTime.parse(value).format(
            DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(Locale("es", "ES"))
        )
    }.getOrElse { value }

    private fun formatSlot(timeSlot: ReservationTimeSlot): String = when (timeSlot) {
        ReservationTimeSlot.MORNING -> getString(R.string.reservations_slot_morning)
        ReservationTimeSlot.AFTERNOON -> getString(R.string.reservations_slot_afternoon)
    }

    private fun formatStatus(status: String): String = when (status) {
        "PENDING" -> getString(R.string.reservations_status_pending)
        "APPROVED" -> getString(R.string.reservations_status_approved)
        "REJECTED" -> getString(R.string.reservations_status_rejected)
        "CANCELLED" -> getString(R.string.reservations_status_cancelled)
        else -> status
    }

    private fun formatRequestType(requestType: String): String = when (requestType) {
        "STUDENT_REQUEST" -> getString(R.string.reservations_request_type_student)
        "MONITOR_DIRECT" -> getString(R.string.reservations_request_type_monitor)
        "ADMIN_DIRECT" -> getString(R.string.reservations_request_type_admin)
        else -> requestType
    }

    companion object {
        fun newInstance() = ReservationsFragment()
    }
}

private data class ReservationSlotOption(
    val value: ReservationTimeSlot,
    val label: String
)
