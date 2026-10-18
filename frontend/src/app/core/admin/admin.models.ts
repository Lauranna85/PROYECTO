export interface PendingMemberRequest {
  id: number;
  firstName: string;
  lastName: string;
  email: string;
  phone: string | null;
  dni: string;
  birthDate: string | null;
  licenseNumber: string | null;
  licenseExpiryDate: string | null;
  memberType: string;
  accountStatus: string;
  roles: string[];
  createdAt: string;
}

export interface AdminMemberSummary {
  id: number;
  firstName: string;
  lastName: string;
  email: string;
  phone: string | null;
  birthDate: string | null;
  dni: string;
  licenseNumber: string | null;
  licenseExpiryDate: string | null;
  accountStatus: string;
  memberType: string;
  bowType: string | null;
  bowCategory: string | null;
  competitionCategory: string | null;
  roles: string[];
}

export interface AdminMemberDirectoryPage {
  items: AdminMemberSummary[];
  hasMore: boolean;
}

export type AdminEditableAccountStatus = 'ACTIVE' | 'DISABLED';

export interface AdminUpdateMemberRequest {
  firstName: string;
  lastName: string;
  email: string;
  phone: string;
  dni: string;
  birthDate: string;
  licenseNumber: string;
  licenseExpiryDate: string;
  memberType: string;
  accountStatus: AdminEditableAccountStatus;
  bowType: string | null;
  bowCategory: string | null;
  competitionCategory: string | null;
}

export interface AdminMemberActionResponse {
  memberId: number;
  accountStatus: string;
  message: string;
}

export interface AdminMemberDirectorySummary {
  totalMembers: number;
  activeMembers: number;
  disabledMembers: number;
}

export interface AdminReservationSummary {
  reservationId: number;
  memberId: number;
  memberFullName: string;
  targetId: number;
  targetCode: string;
  reservationDate: string;
  timeSlot: string;
  status: string;
  requestType: string;
  approvedByMonitorId: number | null;
  approvedAt: string | null;
  notes: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface AdminTrainingClassSummary {
  id: number;
  classDate: string;
  timeSlot: string;
  bowType: string;
  bowCategory: string;
  status: string;
  createdByMonitorId: number;
  createdByMonitorName: string;
  notes: string | null;
  cancellationReason: string | null;
  cancelledAt: string | null;
  requestedEnrollments: number;
  confirmedEnrollments: number;
  rejectedEnrollments: number;
  createdAt: string;
  updatedAt: string;
}

export interface AdminTrainingClassDeletionResponse {
  classSessionId: number;
  deletedEnrollments: number;
  message: string;
}

export interface AdminFataSyncResponse {
  syncRunId: number;
  snapshotId: number;
  sourceCode: string;
  status: string;
  startedAt: string;
  finishedAt: string | null;
  entriesImported: number;
}

export interface AdminFataSyncRunSummary {
  syncRunId: number;
  status: string;
  startedAt: string;
  finishedAt: string | null;
  entriesImported: number | null;
  errorMessage: string | null;
}

export interface AdminFataSourceSummary {
  sourceCode: string;
  sourceName: string;
  seasonLabel: string;
  competitionType: string;
  sourceUrl: string;
  active: boolean;
  syncSupported: boolean;
  latestSyncRunId: number | null;
  latestSyncStatus: string | null;
  latestSyncStartedAt: string | null;
  latestSyncFinishedAt: string | null;
  latestSuccessfulSyncFinishedAt: string | null;
  latestSnapshotFetchedAt: string | null;
  latestEntryCount: number | null;
  latestSyncErrorMessage: string | null;
  recentRuns: AdminFataSyncRunSummary[];
}

export type AdminFataCompetitionType = 'SALA' | 'AIRE_LIBRE';

export interface AdminCreateFataSourceRequest {
  name: string;
  seasonLabel: string;
  competitionType: AdminFataCompetitionType;
  sourceUrl: string;
  active: boolean;
}

export interface MemberRequestDecisionResponse {
  memberId: number;
  firstName: string;
  lastName: string;
  accountStatus: string;
  memberType: string;
  roles: string[];
  approvedAt: string | null;
  message: string;
}
