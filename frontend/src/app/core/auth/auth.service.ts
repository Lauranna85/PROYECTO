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
    this.authState.clear();
    await this.router.navigateByUrl('/login');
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

  private isInvalidSessionError(error: unknown): boolean {
    return error instanceof HttpErrorResponse && [401, 403].includes(error.status);
  }
}
