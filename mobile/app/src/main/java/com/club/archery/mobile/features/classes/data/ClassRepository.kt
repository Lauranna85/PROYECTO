package com.club.archery.mobile.features.classes.data

import com.club.archery.mobile.features.auth.data.AuthRepository

class ClassRepository(
    private val classApiService: ClassApiService,
    private val authRepository: AuthRepository
) {

    suspend fun listClasses(): List<ClassSessionSummary> = authRepository.executeSessionBoundRequest(
        fallbackMessage = "No se pueden cargar las clases en este momento."
    ) {
        classApiService.listClasses()
    }

    suspend fun createClassSession(request: CreateClassSessionRequest): ClassSessionSummary = authRepository.executeSessionBoundRequest(
        fallbackMessage = "No se puede publicar la clase en este momento."
    ) {
        classApiService.createClassSession(request)
    }

    suspend fun enrollInClass(classId: Long): ClassEnrollmentResponse = authRepository.executeSessionBoundRequest(
        fallbackMessage = "No se puede enviar la inscripción a esta clase en este momento."
    ) {
        classApiService.enrollInClass(classId)
    }

    suspend fun getPendingEnrollments(): List<PendingClassEnrollment> = authRepository.executeSessionBoundRequest(
        fallbackMessage = "No se pueden cargar las inscripciones pendientes en este momento."
    ) {
        classApiService.getPendingEnrollments()
    }

    suspend fun confirmEnrollment(classId: Long, enrollmentId: Long): ClassEnrollmentResponse = authRepository.executeSessionBoundRequest(
        fallbackMessage = "No se puede confirmar la inscripción en este momento."
    ) {
        classApiService.confirmEnrollment(classId, enrollmentId)
    }

    suspend fun rejectEnrollment(classId: Long, enrollmentId: Long): ClassEnrollmentResponse = authRepository.executeSessionBoundRequest(
        fallbackMessage = "No se puede rechazar la inscripción en este momento."
    ) {
        classApiService.rejectEnrollment(classId, enrollmentId)
    }
}
