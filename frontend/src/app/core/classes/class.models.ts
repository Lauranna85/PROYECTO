export type ClassTimeSlot = 'MORNING' | 'AFTERNOON';

export type ClassSessionStatus = 'PUBLISHED' | 'CANCELLED' | 'CLOSED';

export type ClassEnrollmentStatus = 'REQUESTED' | 'CONFIRMED' | 'REJECTED' | 'CANCELLED';

export interface ClassStudentEnrollmentSummary {
  enrollmentId: number;
  studentMemberId: number;
  studentName: string;
  status: ClassEnrollmentStatus;
}

export interface ClassSessionSummary {
  id: number;
  classDate: string;
  timeSlot: ClassTimeSlot;
  bowType: string;
  bowCategory: string;
  status: ClassSessionStatus;
  createdByMonitorId: number;
  createdByMonitorName: string;
  notes: string | null;
  cancellationReason: string | null;
  cancelledAt: string | null;
  requestedEnrollments: number;
  confirmedEnrollments: number;
  rejectedEnrollments: number;
  currentUserEnrollmentId: number | null;
  currentUserEnrollmentStatus: ClassEnrollmentStatus | null;
  studentEnrollments: ClassStudentEnrollmentSummary[];
}

export interface CancelClassSessionRequest {
  reason: string;
}

export interface CreateClassSessionRequest {
  classDate: string;
  timeSlot: ClassTimeSlot;
  bowType: string;
  bowCategory: string;
  notes: string | null;
}

export interface ClassEnrollmentResponse {
  enrollmentId: number;
  classSessionId: number;
  studentMemberId: number;
  studentName: string;
  status: ClassEnrollmentStatus;
  reviewedByMonitorId: number | null;
  reviewedAt: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface PendingClassEnrollment {
  enrollmentId: number;
  classSessionId: number;
  classDate: string;
  timeSlot: ClassTimeSlot;
  bowType: string;
  bowCategory: string;
  studentMemberId: number;
  studentName: string;
  status: ClassEnrollmentStatus;
  requestedAt: string;
  notes: string | null;
}
