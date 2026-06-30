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

export interface MemberRequestDecisionResponse {
  memberId: number;
  accountStatus: string;
  memberType: string;
  roles: string[];
  approvedAt: string | null;
  message: string;
}
