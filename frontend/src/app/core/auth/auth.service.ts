import { HttpErrorResponse } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';

import { MemberProfileService } from '../member/member-profile.service';
import { AuthApiService } from './auth-api.service';
import { AuthResponse, AuthTokens, LoginCredentials, MemberProfile, RegisterMemberRequest, RegistrationResponse } from './auth.models';
import { AuthStateService } from './auth-state.service';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private refreshSessionPromise: Promise<boolean> | null = null;

  constructor(
    private readonly authApi: AuthApiService,
    private readonly authState: AuthStateService,
    private readonly memberProfileService: MemberProfileService,
    private readonly router: Router
  ) {}

  async initialize(): Promise<void> {
    this.authState.hydrate();

    if (!this.authState.accessToken()) {
      return;
    }

    try {
      await this.loadCurrentMember();
    } catch (error) {
      this.clearSessionIfInvalid(error);
    }
  }

  async login(credentials: LoginCredentials): Promise<MemberProfile> {
    const response = await firstValueFrom(this.authApi.login(credentials));
    this.authState.setTokens(this.mapTokens(response));

    try {
      return await this.loadCurrentMember();
    } catch (error) {
      this.clearSessionIfInvalid(error);
      throw error;
    }
  }

  async register(request: RegisterMemberRequest): Promise<RegistrationResponse> {
    return firstValueFrom(this.authApi.register(request));
  }

  async loadCurrentMember(): Promise<MemberProfile> {
    return this.memberProfileService.loadProfile();
  }

  async logout(): Promise<void> {
    const refreshToken = this.authState.refreshToken();

    if (refreshToken) {
      try {
        await firstValueFrom(this.authApi.logout({ refreshToken }));
      } catch {
        // La sesión local se cierra aunque el servidor no pueda revocar el token.
      }
    }

    await this.clearSessionAndRedirect();
  }

  async refreshSession(previousAccessToken?: string | null): Promise<boolean> {
    if (this.hasRotatedAccessToken(previousAccessToken)) {
      return true;
    }

    if (this.refreshSessionPromise) {
      return this.refreshSessionPromise;
    }

    this.refreshSessionPromise = this.performRefreshSession();

    try {
      return await this.refreshSessionPromise;
    } finally {
      this.refreshSessionPromise = null;
    }
  }

  async handleExpiredSession(): Promise<void> {
    await this.clearSessionAndRedirect();
  }

  private mapTokens(response: AuthResponse): AuthTokens {
    return {
      accessToken: response.accessToken,
      refreshToken: response.refreshToken,
      tokenType: response.tokenType,
      expiresIn: response.expiresIn,
      accountStatus: response.accountStatus
    };
  }

  private clearSessionIfInvalid(error: unknown): void {
    if (!this.isInvalidSessionError(error)) {
      return;
    }

    this.authState.clear();
  }

  private async performRefreshSession(): Promise<boolean> {
    const refreshToken = this.authState.refreshToken();

    if (!refreshToken) {
      this.authState.clear();
      return false;
    }

    try {
      const response = await firstValueFrom(this.authApi.refresh({ refreshToken }));
      this.authState.setTokens(this.mapTokens(response));
      return true;
    } catch (error) {
      if (this.isInvalidSessionError(error)) {
        this.authState.clear();
        return false;
      }

      throw error;
    }
  }

  private hasRotatedAccessToken(previousAccessToken?: string | null): boolean {
    const currentAccessToken = this.authState.accessToken();

    return Boolean(previousAccessToken && currentAccessToken && previousAccessToken !== currentAccessToken);
  }

  private async clearSessionAndRedirect(): Promise<void> {
    this.authState.clear();
    await this.router.navigateByUrl('/login');
  }

  private isInvalidSessionError(error: unknown): boolean {
    return error instanceof HttpErrorResponse && [401, 403].includes(error.status);
  }
}
