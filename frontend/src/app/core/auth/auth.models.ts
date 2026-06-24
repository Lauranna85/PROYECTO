export interface LoginCredentials {
  email: string;
  password: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresIn: number;
  accountStatus: string;
  message: string;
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
