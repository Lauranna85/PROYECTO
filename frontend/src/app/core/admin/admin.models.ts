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

export interface MemberRequestDecisionResponse {
  memberId: number;
  accountStatus: string;
  memberType: string;
  roles: string[];
  approvedAt: string | null;
  message: string;
}
