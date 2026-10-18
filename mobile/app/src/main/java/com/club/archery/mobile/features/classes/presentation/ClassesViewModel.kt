package com.club.archery.mobile.features.classes.presentation

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.club.archery.mobile.features.auth.data.AppException
import com.club.archery.mobile.features.auth.data.AuthRepository
import com.club.archery.mobile.features.auth.data.MemberProfile
import com.club.archery.mobile.features.classes.data.ClassEnrollmentResponse
import com.club.archery.mobile.features.classes.data.ClassRepository
import com.club.archery.mobile.features.classes.data.ClassSessionSummary
import com.club.archery.mobile.features.classes.data.CreateClassSessionRequest
import com.club.archery.mobile.features.classes.data.PendingClassEnrollment
import com.club.archery.mobile.shared.catalog.MemberOptionCatalog
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Comparator

class ClassesViewModel(
    private val classRepository: ClassRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableLiveData(
        ClassesUiState(
            selectedDate = LocalDate.now().toString(),
            isClassesLoading = true,
            createForm = CreateClassFormState(classDate = LocalDate.now().toString())
        )
    )

    val uiState: LiveData<ClassesUiState> = _uiState

    init {
        refreshScreenData()
    }

    fun onDateSelected(classDate: String) {
        val currentState = _uiState.value ?: return
        if (currentState.selectedDate == classDate) {
            return
        }

        _uiState.value = currentState.copy(
            selectedDate = classDate,
            createForm = currentState.createForm.copy(classDate = classDate),
            successMessage = null,
            actionErrorMessage = null
        ).withVisibleClasses()
    }

    fun onCreateClassDateSelected(classDate: String) {
        val currentState = _uiState.value ?: return
        if (!currentState.isMonitor || currentState.createForm.classDate == classDate) {
            return
        }

        _uiState.value = currentState.copy(
            createForm = currentState.createForm.copy(classDate = classDate),
            successMessage = null,
            actionErrorMessage = null
        )
    }

    fun onCreateClassTimeSlotSelected(timeSlot: String) {
        val currentState = _uiState.value ?: return
        if (!currentState.isMonitor || currentState.createForm.timeSlot == timeSlot) {
            return
        }

        _uiState.value = currentState.copy(
            createForm = currentState.createForm.copy(timeSlot = timeSlot),
            successMessage = null,
            actionErrorMessage = null
        )
    }

    fun onCreateClassBowTypeSelected(bowType: String) {
        val currentState = _uiState.value ?: return
        if (!currentState.isMonitor) {
            return
        }

        val normalizedBowCategory = MemberOptionCatalog.normalizeBowCategory(
            bowType,
            currentState.createForm.bowCategory
        )

        _uiState.value = currentState.copy(
            createForm = currentState.createForm.copy(
                bowType = bowType,
                bowCategory = normalizedBowCategory,
                shouldShowBowCategoryChoice = MemberOptionCatalog.shouldShowBowCategoryChoice(bowType)
            ),
            successMessage = null,
            actionErrorMessage = null
        )
    }

    fun onCreateClassBowCategorySelected(bowCategory: String) {
        val currentState = _uiState.value ?: return
        if (!currentState.isMonitor || currentState.createForm.bowCategory == bowCategory) {
            return
        }

        _uiState.value = currentState.copy(
            createForm = currentState.createForm.copy(bowCategory = bowCategory),
            successMessage = null,
            actionErrorMessage = null
        )
    }

    fun onCreateClassNotesChanged(notes: String) {
        val currentState = _uiState.value ?: return
        if (!currentState.isMonitor || currentState.createForm.notes == notes) {
            return
        }

        _uiState.value = currentState.copy(
            createForm = currentState.createForm.copy(notes = notes),
            successMessage = null,
            actionErrorMessage = null
        )
    }

    fun createClassSession() {
        val currentState = _uiState.value ?: return
        if (!currentState.isMonitor || currentState.isCreateSubmitting) {
            return
        }

        _uiState.value = currentState.copy(
            isCreateSubmitting = true,
            successMessage = null,
            actionErrorMessage = null
        )

        viewModelScope.launch {
            val request = currentState.createForm.toRequest()

            runCatching {
                classRepository.createClassSession(request)
            }.onSuccess { createdClass ->
                val latestState = _uiState.value ?: currentState
                _uiState.value = latestState.copy(
                    selectedDate = createdClass.classDate,
                    createForm = CreateClassFormState(classDate = createdClass.classDate),
                    latestCreatedClass = createdClass,
                    successMessage = "La clase se publicó correctamente.",
                    actionErrorMessage = null,
                    isCreateSubmitting = false
                ).withVisibleClasses()
                loadClassesInternal()
                if (_uiState.value?.isPrivileged == true) {
                    _uiState.value = _uiState.value?.copy(isPendingLoading = true, pendingErrorMessage = null)
                    loadPendingEnrollmentsInternal()
                }
            }.onFailure { throwable ->
                _uiState.value = (_uiState.value ?: currentState).copy(
                    actionErrorMessage = (throwable as? AppException)?.message
                        ?: "No se puede publicar la clase en este momento.",
                    successMessage = null,
                    isCreateSubmitting = false
                )
            }
        }
    }

    fun refreshClasses() {
        val currentState = _uiState.value ?: return
        _uiState.value = currentState.copy(
            isClassesLoading = true,
            classesErrorMessage = null,
            successMessage = null,
            actionErrorMessage = null
        )

        viewModelScope.launch {
            loadClassesInternal()
        }
    }

    fun refreshPendingEnrollments() {
        val currentState = _uiState.value ?: return
        if (!currentState.isPrivileged) {
            return
        }

        _uiState.value = currentState.copy(
            isPendingLoading = true,
            pendingErrorMessage = null,
            successMessage = null,
            actionErrorMessage = null
        )

        viewModelScope.launch {
            loadPendingEnrollmentsInternal()
        }
    }

    fun enrollInClass(classSessionId: Long) {
        val currentState = _uiState.value ?: return
        if (!currentState.isStudent) {
            return
        }

        runEnrollmentAction(
            actionKey = "enroll-$classSessionId",
            action = { classRepository.enrollInClass(classSessionId) },
            successMessage = { response ->
                if (response.status == "REQUESTED") {
                    "La inscripción se envió correctamente y quedó pendiente de revisión."
                } else {
                    "La inscripción se confirmó correctamente."
                }
            }
        )
    }

    fun confirmEnrollment(classSessionId: Long, enrollmentId: Long) {
        val currentState = _uiState.value ?: return
        if (!currentState.isPrivileged) {
            return
        }

        runEnrollmentAction(
            actionKey = "confirm-$enrollmentId",
            action = { classRepository.confirmEnrollment(classSessionId, enrollmentId) },
            successMessage = { "La inscripción se confirmó correctamente." }
        )
    }

    fun rejectEnrollment(classSessionId: Long, enrollmentId: Long) {
        val currentState = _uiState.value ?: return
        if (!currentState.isPrivileged) {
            return
        }

        runEnrollmentAction(
            actionKey = "reject-$enrollmentId",
            action = { classRepository.rejectEnrollment(classSessionId, enrollmentId) },
            successMessage = { "La inscripción se rechazó correctamente." }
        )
    }

    private fun refreshScreenData() {
        viewModelScope.launch {
            applyMemberContext(resolveMemberProfile())
            loadClassesInternal()

            if (_uiState.value?.isPrivileged == true) {
                _uiState.value = _uiState.value?.copy(isPendingLoading = true, pendingErrorMessage = null)
                loadPendingEnrollmentsInternal()
            }
        }
    }

    private suspend fun resolveMemberProfile(): MemberProfile? {
        val cachedProfile = authRepository.sessionState.value.memberProfile
        if (cachedProfile != null) {
            return cachedProfile
        }

        return runCatching { authRepository.loadCurrentMemberProfile() }.getOrNull()
    }

    private fun applyMemberContext(memberProfile: MemberProfile?) {
        val currentState = _uiState.value ?: ClassesUiState(selectedDate = LocalDate.now().toString())
        val roles = memberProfile?.roles.orEmpty()
        val isAdmin = roles.contains("ROLE_ADMIN")
        val isPrivileged = isAdmin || roles.contains("ROLE_MONITOR")
        val isMonitor = roles.contains("ROLE_MONITOR") && !isAdmin
        val isStudent = roles.contains("ROLE_STUDENT")

        _uiState.value = currentState.copy(
            currentMemberId = memberProfile?.id,
            roles = roles,
            isStudent = isStudent,
            isPrivileged = isPrivileged,
            isAdmin = isAdmin,
            isMonitor = isMonitor,
            createForm = currentState.createForm.copy(
                shouldShowBowCategoryChoice = MemberOptionCatalog.shouldShowBowCategoryChoice(currentState.createForm.bowType)
            )
        ).withVisibleClasses()
    }

    private suspend fun loadClassesInternal() {
        runCatching {
            classRepository.listClasses()
        }.onSuccess { classes ->
            val currentState = _uiState.value ?: return@onSuccess
            _uiState.value = currentState.copy(
                isClassesLoading = false,
                classes = classes,
                classesErrorMessage = null
            ).withVisibleClasses()
        }.onFailure { throwable ->
            val currentState = _uiState.value ?: return@onFailure
            _uiState.value = currentState.copy(
                isClassesLoading = false,
                classes = emptyList(),
                visibleClasses = emptyList(),
                classesErrorMessage = (throwable as? AppException)?.message
                    ?: "No se pueden cargar las clases en este momento."
            )
        }
    }

    private suspend fun loadPendingEnrollmentsInternal() {
        runCatching {
            classRepository.getPendingEnrollments()
        }.onSuccess { pendingEnrollments ->
            val currentState = _uiState.value ?: return@onSuccess
            _uiState.value = currentState.copy(
                isPendingLoading = false,
                pendingEnrollments = pendingEnrollments,
                pendingErrorMessage = null
            )
        }.onFailure { throwable ->
            val currentState = _uiState.value ?: return@onFailure
            _uiState.value = currentState.copy(
                isPendingLoading = false,
                pendingEnrollments = emptyList(),
                pendingErrorMessage = (throwable as? AppException)?.message
                    ?: "No se pueden cargar las inscripciones pendientes en este momento."
            )
        }
    }

    private fun runEnrollmentAction(
        actionKey: String,
        action: suspend () -> ClassEnrollmentResponse,
        successMessage: (ClassEnrollmentResponse) -> String
    ) {
        val currentState = _uiState.value ?: return
        _uiState.value = currentState.copy(
            busyActionKey = actionKey,
            actionErrorMessage = null,
            successMessage = null,
            pendingErrorMessage = null
        )

        viewModelScope.launch {
            runCatching {
                action()
            }.onSuccess { response ->
                val latestState = _uiState.value ?: currentState
                _uiState.value = latestState.copy(
                    latestEnrollmentAction = response,
                    actionErrorMessage = null,
                    successMessage = successMessage(response)
                )
                loadClassesInternal()
                if (_uiState.value?.isPrivileged == true) {
                    _uiState.value = _uiState.value?.copy(isPendingLoading = true, pendingErrorMessage = null)
                    loadPendingEnrollmentsInternal()
                }
            }.onFailure { throwable ->
                _uiState.value = (_uiState.value ?: currentState).copy(
                    actionErrorMessage = (throwable as? AppException)?.message
                        ?: "No se puede actualizar la inscripción en este momento.",
                    successMessage = null
                )
            }

            _uiState.value = (_uiState.value ?: currentState).copy(busyActionKey = null)
        }
    }

    private fun ClassesUiState.withVisibleClasses(): ClassesUiState {
        val filteredClasses = classes
            .filter { classSession -> classSession.classDate == selectedDate }
            .filter { classSession ->
                when {
                    isStudent -> {
                        classSession.status == "PUBLISHED" ||
                            (classSession.status == "CANCELLED" && classSession.currentUserEnrollmentStatus == "CONFIRMED")
                    }
                    else -> true
                }
            }
            .sortedWith(Comparator { left, right -> compareClasses(left, right) })

        return copy(visibleClasses = filteredClasses)
    }

    private fun compareClasses(left: ClassSessionSummary, right: ClassSessionSummary): Int {
        val slotComparison = timeSlotOrder(left.timeSlot) - timeSlotOrder(right.timeSlot)
        if (slotComparison != 0) {
            return slotComparison
        }

        val statusComparison = statusOrder(left.status) - statusOrder(right.status)
        if (statusComparison != 0) {
            return statusComparison
        }

        val creatorComparison = left.createdByMonitorName.compareTo(right.createdByMonitorName, ignoreCase = true)
        if (creatorComparison != 0) {
            return creatorComparison
        }

        return left.id.compareTo(right.id)
    }

    private fun timeSlotOrder(timeSlot: String): Int = if (timeSlot == "MORNING") 0 else 1

    private fun statusOrder(status: String): Int = when (status) {
        "PUBLISHED" -> 0
        "CANCELLED" -> 1
        else -> 2
    }
}

data class ClassesUiState(
    val selectedDate: String,
    val createForm: CreateClassFormState = CreateClassFormState(classDate = LocalDate.now().toString()),
    val currentMemberId: Long? = null,
    val roles: List<String> = emptyList(),
    val isStudent: Boolean = false,
    val isPrivileged: Boolean = false,
    val isAdmin: Boolean = false,
    val isMonitor: Boolean = false,
    val isClassesLoading: Boolean = false,
    val isCreateSubmitting: Boolean = false,
    val isPendingLoading: Boolean = false,
    val busyActionKey: String? = null,
    val classes: List<ClassSessionSummary> = emptyList(),
    val visibleClasses: List<ClassSessionSummary> = emptyList(),
    val pendingEnrollments: List<PendingClassEnrollment> = emptyList(),
    val latestCreatedClass: ClassSessionSummary? = null,
    val latestEnrollmentAction: ClassEnrollmentResponse? = null,
    val classesErrorMessage: String? = null,
    val pendingErrorMessage: String? = null,
    val actionErrorMessage: String? = null,
    val successMessage: String? = null
)

data class CreateClassFormState(
    val classDate: String,
    val timeSlot: String = "MORNING",
    val bowType: String = "RECURVE",
    val bowCategory: String = "OLYMPIC",
    val notes: String = "",
    val shouldShowBowCategoryChoice: Boolean = true
) {
    fun toRequest(): CreateClassSessionRequest = CreateClassSessionRequest(
        classDate = classDate,
        timeSlot = timeSlot,
        bowType = bowType,
        bowCategory = MemberOptionCatalog.normalizeBowCategory(bowType, bowCategory),
        notes = notes.trim().takeIf { it.isNotBlank() }
    )
}
