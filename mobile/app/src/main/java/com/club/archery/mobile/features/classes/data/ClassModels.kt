package com.club.archery.mobile.features.classes.data

data class ClassStudentEnrollmentSummary(
    val enrollmentId: Long,
    val studentMemberId: Long,
    val studentName: String,
    val status: String
)

data class ClassSessionSummary(
    val id: Long,
    val classDate: String,
    val timeSlot: String,
    val bowType: String,
    val bowCategory: String,
    val status: String,
    val createdByMonitorId: Long,
    val createdByMonitorName: String,
    val notes: String?,
    val cancellationReason: String?,
    val cancelledAt: String?,
    val requestedEnrollments: Long,
    val confirmedEnrollments: Long,
    val rejectedEnrollments: Long,
    val currentUserEnrollmentId: Long?,
    val currentUserEnrollmentStatus: String?,
    val studentEnrollments: List<ClassStudentEnrollmentSummary>
)

data class ClassEnrollmentResponse(
    val enrollmentId: Long,
    val classSessionId: Long,
    val studentMemberId: Long,
    val studentName: String,
    val status: String,
    val reviewedByMonitorId: Long?,
    val reviewedAt: String?,
    val createdAt: String,
    val updatedAt: String
)

data class CreateClassSessionRequest(
    val classDate: String,
    val timeSlot: String,
    val bowType: String,
    val bowCategory: String,
    val notes: String?
)

data class PendingClassEnrollment(
    val enrollmentId: Long,
    val classSessionId: Long,
    val classDate: String,
    val timeSlot: String,
    val bowType: String,
    val bowCategory: String,
    val studentMemberId: Long,
    val studentName: String,
    val status: String,
    val requestedAt: String,
    val notes: String?
)
