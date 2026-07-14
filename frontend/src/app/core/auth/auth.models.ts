export interface LoginCredentials {
  email: string;
  password: string;
}

export interface RegisterMemberRequest {
  firstName: string;
  lastName: string;
  email: string;
  password: string;
  phone: string;
  birthDate: string;
  dni: string;
  licenseNumber: string;
  licenseExpiryDate: string;
  memberType: string;
  bowType: string | null;
  bowCategory: string | null;
  competitionCategory: string | null;
}

export interface RegistrationResponse {
  memberId: number;
  email: string;
  accountStatus: string;
  memberType: string;
  roles: string[];
  message: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresIn: number;
  accountStatus: string;
  message: string;
}

export interface RefreshTokenRequest {
  refreshToken: string;
}

export interface AuthTokens {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresIn: number;
  accountStatus: string;
}

export interface MemberProfile {
  id: number;
  firstName: string;
  lastName: string;
  email: string;
  phone: string | null;
  birthDate: string | null;
  dni: string | null;
  licenseNumber: string | null;
  licenseExpiryDate: string | null;
  accountStatus: string;
  memberType: string;
  bowType: string | null;
  bowCategory: string | null;
  competitionCategory: string | null;
  roles: string[];
}

export interface AuthSession {
  tokens: AuthTokens;
  member: MemberProfile | null;
}

export interface ApiErrorResponse {
  timestamp?: string;
  status?: number;
  code?: string;
  message?: string;
  path?: string;
}
