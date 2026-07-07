import { MemberProfile } from '../auth/auth.models';

export interface UpdateMemberProfileRequest {
  firstName: string;
  lastName: string;
  phone: string;
  bowType: string | null;
  bowCategory: string | null;
  competitionCategory: string | null;
}

export type EditableMemberProfile = Pick<
  MemberProfile,
  'firstName' | 'lastName' | 'phone' | 'bowType' | 'bowCategory' | 'competitionCategory'
>;

export interface AdminContactChangeRequest {
  email: string;
  phone: string;
}

export interface AdminContactChangeRequestResponse {
  deliveryMode: 'LOG_ONLY' | 'EMAIL';
  destinationEmail: string;
  expiresAt: string;
  message: string;
}

export interface AdminContactChangeConfirmRequest {
  code: string;
}

export interface AdminContactChangeConfirmResponse {
  member: MemberProfile;
  message: string;
}
