package com.club.archery.mobile.features.classes.presentation

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.viewModels
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.club.archery.mobile.ArcheryClubApplication
import com.club.archery.mobile.R
import com.club.archery.mobile.databinding.FragmentClassesBinding
import com.club.archery.mobile.shared.catalog.MemberOptionCatalog
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

class ClassesFragment : Fragment() {

    private var _binding: FragmentClassesBinding? = null
    private val binding: FragmentClassesBinding
        get() = checkNotNull(_binding)

    private val classSessionAdapter = ClassSessionAdapter { classSession ->
        viewModel.enrollInClass(classSession.id)
    }

    private val pendingEnrollmentAdapter = PendingEnrollmentAdapter(
        onConfirmClick = { enrollment ->
            viewModel.confirmEnrollment(enrollment.classSessionId, enrollment.enrollmentId)
        },
        onRejectClick = { enrollment ->
            viewModel.rejectEnrollment(enrollment.classSessionId, enrollment.enrollmentId)
        }
    )

    private val viewModel: ClassesViewModel by viewModels {
        val appContainer = (requireActivity().application as ArcheryClubApplication).appContainer
        ClassesViewModelFactory(
            classRepository = appContainer.classRepository,
            authRepository = appContainer.authRepository
        )
    }

    private val timeSlotOptions by lazy {
        listOf(
            ClassCreationOption("MORNING", getString(R.string.classes_time_slot_morning)),
            ClassCreationOption("AFTERNOON", getString(R.string.classes_time_slot_afternoon))
        )
    }

    private val bowTypeOptions by lazy {
        MemberOptionCatalog.bowTypes
            .filter { it.value.isNotBlank() }
            .map { ClassCreationOption(it.value, getString(it.labelResId)) }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentClassesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerViews()
        setupCreateClassForm()
        setupFilters()
        observeViewModel()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupRecyclerViews() {
        binding.classesRecyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.classesRecyclerView.adapter = classSessionAdapter
        binding.classesRecyclerView.isNestedScrollingEnabled = false

        binding.pendingRecyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.pendingRecyclerView.adapter = pendingEnrollmentAdapter
        binding.pendingRecyclerView.isNestedScrollingEnabled = false
    }

    private fun setupFilters() {
        binding.dateInput.setOnClickListener { openDatePicker() }
        binding.dateInput.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                openDatePicker()
            }
        }

        binding.refreshClassesButton.setOnClickListener {
            viewModel.refreshClasses()
        }

        binding.resetDateButton.setOnClickListener {
            viewModel.onDateSelected(LocalDate.now().toString())
        }

        binding.refreshPendingButton.setOnClickListener {
            viewModel.refreshPendingEnrollments()
        }
    }

    private fun setupCreateClassForm() {
        binding.createClassTimeSlotInput.setAdapter(createAdapter(timeSlotOptions))
        binding.createClassBowTypeInput.setAdapter(createAdapter(bowTypeOptions))

        binding.createClassDateInput.setOnClickListener { openCreateClassDatePicker() }
        binding.createClassDateInput.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                openCreateClassDatePicker()
            }
        }

        binding.createClassTimeSlotInput.setOnItemClickListener { _, _, position, _ ->
            viewModel.onCreateClassTimeSlotSelected(timeSlotOptions[position].value)
        }
        binding.createClassBowTypeInput.setOnItemClickListener { _, _, position, _ ->
            binding.createClassBowCategoryLayout.error = null
            viewModel.onCreateClassBowTypeSelected(bowTypeOptions[position].value)
        }
        binding.createClassBowCategoryInput.setOnItemClickListener { _, _, position, _ ->
            val state = viewModel.uiState.value ?: return@setOnItemClickListener
            val bowCategoryOptions = resolveBowCategoryOptions(state.createForm.bowType)
            binding.createClassBowCategoryLayout.error = null
            viewModel.onCreateClassBowCategorySelected(bowCategoryOptions[position].value)
        }
        binding.createClassNotesInput.doAfterTextChanged {
            binding.createClassNotesLayout.error = null
            viewModel.onCreateClassNotesChanged(it?.toString().orEmpty())
        }
        binding.createClassButton.setOnClickListener {
            if (validateCreateClassForm()) {
                viewModel.createClassSession()
            }
        }
    }

    private fun observeViewModel() {
        viewModel.uiState.observe(viewLifecycleOwner) { state ->
            val selectedDateLabel = formatDate(state.selectedDate)
            if (binding.dateInput.text?.toString() != selectedDateLabel) {
                binding.dateInput.setText(selectedDateLabel)
            }

            binding.classesErrorMessage.apply {
                text = state.classesErrorMessage
                visibility = if (state.classesErrorMessage.isNullOrBlank()) View.GONE else View.VISIBLE
            }
            binding.pendingErrorMessage.apply {
                text = state.pendingErrorMessage
                visibility = if (state.pendingErrorMessage.isNullOrBlank()) View.GONE else View.VISIBLE
            }
            binding.actionErrorMessage.apply {
                text = state.actionErrorMessage
                visibility = if (state.actionErrorMessage.isNullOrBlank()) View.GONE else View.VISIBLE
            }
            binding.successMessage.apply {
                text = state.successMessage
                visibility = if (state.successMessage.isNullOrBlank()) View.GONE else View.VISIBLE
            }

            binding.scheduleTitle.text = when {
                state.isStudent -> getString(R.string.classes_schedule_student_title)
                state.isMonitor -> getString(R.string.classes_schedule_monitor_title)
                else -> getString(R.string.classes_schedule_admin_title)
            }
            binding.scheduleSummary.text = when {
                state.isStudent -> getString(R.string.classes_schedule_student_summary)
                state.isMonitor -> getString(R.string.classes_schedule_monitor_summary)
                else -> getString(R.string.classes_schedule_admin_summary)
            }

            bindCreateClassState(state)

            binding.refreshClassesButton.text = getString(
                if (state.isClassesLoading) R.string.classes_refresh_loading_cta else R.string.classes_refresh_cta
            )
            binding.refreshClassesButton.isEnabled = !state.isClassesLoading
            binding.resetDateButton.isEnabled = state.selectedDate != LocalDate.now().toString()

            binding.classesLoading.visibility = if (state.isClassesLoading) View.VISIBLE else View.GONE
            binding.classesEmptyState.visibility = if (!state.isClassesLoading && state.visibleClasses.isEmpty()) View.VISIBLE else View.GONE
            binding.classesEmptyState.text = emptyScheduleMessage(state)

            binding.selectedDateSummary.visibility = if (!state.isClassesLoading && state.visibleClasses.isNotEmpty()) View.VISIBLE else View.GONE
            binding.selectedDateSummary.text = selectedDaySummaryMessage(state)

            classSessionAdapter.submit(
                nextItems = state.visibleClasses,
                isStudent = state.isStudent,
                busyActionKey = state.busyActionKey
            )

            binding.latestCreatedClassCard.visibility = if (state.latestCreatedClass == null || !state.isMonitor) View.GONE else View.VISIBLE
            state.latestCreatedClass?.let(::bindLatestCreatedClass)

            binding.latestEnrollmentCard.visibility = if (state.latestEnrollmentAction == null) View.GONE else View.VISIBLE
            state.latestEnrollmentAction?.let(::bindLatestEnrollment)

            binding.pendingSection.visibility = if (state.isPrivileged) View.VISIBLE else View.GONE
            binding.pendingLoading.visibility = if (state.isPendingLoading) View.VISIBLE else View.GONE
            binding.pendingEmptyState.visibility = if (state.isPrivileged && !state.isPendingLoading && state.pendingEnrollments.isEmpty()) View.VISIBLE else View.GONE
            binding.refreshPendingButton.text = getString(
                if (state.isPendingLoading) R.string.classes_pending_refresh_loading_cta else R.string.classes_pending_refresh_cta
            )
            binding.refreshPendingButton.isEnabled = !state.isPendingLoading

            pendingEnrollmentAdapter.submit(
                nextItems = state.pendingEnrollments,
                busyActionKey = state.busyActionKey
            )
        }
    }

    private fun bindCreateClassState(state: ClassesUiState) {
        binding.createClassCard.visibility = if (state.isMonitor) View.VISIBLE else View.GONE

        val classDateLabel = formatDate(state.createForm.classDate)
        if (binding.createClassDateInput.text?.toString() != classDateLabel) {
            binding.createClassDateInput.setText(classDateLabel)
        }

        bindOptionValue(binding.createClassTimeSlotInput.text?.toString().orEmpty(), state.createForm.timeSlot, timeSlotOptions) {
            binding.createClassTimeSlotInput.setText(it, false)
        }
        bindOptionValue(binding.createClassBowTypeInput.text?.toString().orEmpty(), state.createForm.bowType, bowTypeOptions) {
            binding.createClassBowTypeInput.setText(it, false)
        }

        val bowCategoryOptions = resolveBowCategoryOptions(state.createForm.bowType)
        binding.createClassBowCategoryInput.setAdapter(createAdapter(bowCategoryOptions))
        bindOptionValue(
            binding.createClassBowCategoryInput.text?.toString().orEmpty(),
            MemberOptionCatalog.normalizeBowCategory(state.createForm.bowType, state.createForm.bowCategory),
            bowCategoryOptions
        ) {
            binding.createClassBowCategoryInput.setText(it, false)
        }
        binding.createClassBowCategoryLayout.visibility = if (state.createForm.shouldShowBowCategoryChoice) View.VISIBLE else View.GONE

        if (binding.createClassNotesInput.text?.toString() != state.createForm.notes) {
            binding.createClassNotesInput.setText(state.createForm.notes)
            binding.createClassNotesInput.setSelection(state.createForm.notes.length)
        }

        binding.createClassButton.isEnabled = !state.isCreateSubmitting
        binding.createClassButton.text = getString(
            if (state.isCreateSubmitting) R.string.classes_create_loading_cta else R.string.classes_create_cta
        )
        binding.createClassLoading.visibility = if (state.isCreateSubmitting) View.VISIBLE else View.GONE
    }

    private fun bindLatestCreatedClass(classSession: com.club.archery.mobile.features.classes.data.ClassSessionSummary) {
        binding.latestCreatedClassDate.text = getString(
            R.string.classes_create_latest_date_value,
            formatDate(classSession.classDate)
        )
        binding.latestCreatedClassTimeSlot.text = getString(
            R.string.classes_create_latest_slot_value,
            formatEnum(classSession.timeSlot)
        )
        binding.latestCreatedClassBowSetup.text = getString(
            R.string.classes_create_latest_bow_value,
            formatEnum(classSession.bowType),
            formatEnum(classSession.bowCategory)
        )
        binding.latestCreatedClassNotes.text = getString(
            R.string.classes_create_latest_notes_value,
            classSession.notes?.trim()?.takeIf { it.isNotBlank() } ?: getString(R.string.classes_no_notes)
        )
    }

    private fun bindLatestEnrollment(enrollment: com.club.archery.mobile.features.classes.data.ClassEnrollmentResponse) {
        binding.latestEnrollmentStudent.text = getString(
            R.string.classes_latest_student_value,
            enrollment.studentName
        )
        binding.latestEnrollmentStatus.text = getString(
            R.string.classes_latest_status_value,
            formatEnum(enrollment.status)
        )
        binding.latestEnrollmentCreatedAt.text = getString(
            R.string.classes_latest_created_at_value,
            formatDateTime(enrollment.createdAt)
        )
        binding.latestEnrollmentReviewedAt.text = getString(
            R.string.classes_latest_reviewed_at_value,
            enrollment.reviewedAt?.let(::formatDateTime) ?: getString(R.string.classes_not_reviewed)
        )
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
        ).show()
    }

    private fun openCreateClassDatePicker() {
        val selectedDate = viewModel.uiState.value?.createForm?.classDate?.let(LocalDate::parse) ?: LocalDate.now()

        DatePickerDialog(
            requireContext(),
            { _, year, month, dayOfMonth ->
                binding.createClassDateLayout.error = null
                viewModel.onCreateClassDateSelected(LocalDate.of(year, month + 1, dayOfMonth).toString())
            },
            selectedDate.year,
            selectedDate.monthValue - 1,
            selectedDate.dayOfMonth
        ).show()
    }

    private fun validateCreateClassForm(): Boolean {
        val state = viewModel.uiState.value ?: return false
        var isValid = true

        binding.createClassDateLayout.error = null
        binding.createClassBowCategoryLayout.error = null
        binding.createClassNotesLayout.error = null

        if (state.createForm.classDate.isBlank()) {
            binding.createClassDateLayout.error = getString(R.string.classes_validation_date_required)
            isValid = false
        }
        if (state.createForm.shouldShowBowCategoryChoice && state.createForm.bowCategory.isBlank()) {
            binding.createClassBowCategoryLayout.error = getString(R.string.classes_validation_bow_category_required)
            isValid = false
        }
        if (state.createForm.notes.length > 1000) {
            binding.createClassNotesLayout.error = getString(R.string.classes_validation_notes_too_long)
            isValid = false
        }

        return isValid
    }

    private fun emptyScheduleMessage(state: ClassesUiState): String = when {
        state.isClassesLoading -> ""
        state.isStudent -> getString(R.string.classes_empty_student)
        state.isMonitor -> getString(R.string.classes_empty_monitor)
        else -> getString(R.string.classes_empty_admin)
    }

    private fun selectedDaySummaryMessage(state: ClassesUiState): String {
        val visibleCount = state.visibleClasses.size
        val cancelledCount = state.visibleClasses.count { it.status == "CANCELLED" }
        val dateLabel = formatDate(state.selectedDate)
        return when {
            state.isStudent -> getString(R.string.classes_selected_day_student_summary, dateLabel, visibleCount)
            cancelledCount > 0 -> getString(R.string.classes_selected_day_with_cancellations_summary, dateLabel, visibleCount, cancelledCount)
            else -> getString(R.string.classes_selected_day_summary, dateLabel, visibleCount)
        }
    }

    private fun createAdapter(options: List<ClassCreationOption>): ArrayAdapter<String> =
        ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, options.map { it.label })

    private fun bindOptionValue(currentLabel: String, value: String, options: List<ClassCreationOption>, setter: (String) -> Unit) {
        val label = options.firstOrNull { it.value == value }?.label.orEmpty()
        if (currentLabel != label) {
            setter(label)
        }
    }

    private fun resolveBowCategoryOptions(bowType: String): List<ClassCreationOption> =
        MemberOptionCatalog.resolveBowCategories(bowType)
            .filter { it.value.isNotBlank() }
            .map { ClassCreationOption(it.value, getString(it.labelResId)) }

    private fun formatDate(value: String): String = runCatching {
        LocalDate.parse(value).format(
            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale("es", "ES"))
        )
    }.getOrElse { value }

    private fun formatDateTime(value: String): String = runCatching {
        OffsetDateTime.parse(value).format(
            DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
                .withLocale(Locale("es", "ES"))
        )
    }.getOrElse { value }

    private fun formatEnum(value: String): String = when (value) {
        "MORNING" -> getString(R.string.classes_time_slot_morning)
        "AFTERNOON" -> getString(R.string.classes_time_slot_afternoon)
        "REQUESTED" -> getString(R.string.classes_enrollment_requested)
        "CONFIRMED" -> getString(R.string.classes_enrollment_confirmed)
        "REJECTED" -> getString(R.string.classes_enrollment_rejected)
        "PUBLISHED" -> getString(R.string.classes_status_published)
        "CANCELLED" -> getString(R.string.classes_status_cancelled)
        "CLOSED" -> getString(R.string.classes_status_closed)
        "RECURVE" -> getString(R.string.profile_bow_type_recurve)
        "TRADITIONAL" -> getString(R.string.profile_bow_type_traditional)
        "COMPOUND" -> getString(R.string.profile_bow_type_compound)
        "OLYMPIC" -> getString(R.string.profile_bow_category_olympic)
        "BAREBOW" -> getString(R.string.profile_bow_category_barebow)
        else -> value.lowercase(Locale.getDefault())
            .split('_')
            .joinToString(" ") { token ->
                token.replaceFirstChar {
                    if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
                }
            }
    }

    companion object {
        fun newInstance() = ClassesFragment()
    }
}

private data class ClassCreationOption(
    val value: String,
    val label: String
)
