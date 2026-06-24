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
