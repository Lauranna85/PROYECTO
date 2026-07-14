import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { APP_ENVIRONMENT } from '../config/app-environment.token';
import { AuthResponse, LoginCredentials, RefreshTokenRequest, RegisterMemberRequest, RegistrationResponse } from './auth.models';

@Injectable({ providedIn: 'root' })
export class AuthApiService {
  private readonly httpClient = inject(HttpClient);
  private readonly environment = inject(APP_ENVIRONMENT);

  login(credentials: LoginCredentials): Observable<AuthResponse> {
    return this.httpClient.post<AuthResponse>(`${this.environment.apiBaseUrl}/auth/login`, credentials);
  }

  register(request: RegisterMemberRequest): Observable<RegistrationResponse> {
    return this.httpClient.post<RegistrationResponse>(`${this.environment.apiBaseUrl}/auth/register`, request);
  }

  refresh(request: RefreshTokenRequest): Observable<AuthResponse> {
    return this.httpClient.post<AuthResponse>(`${this.environment.apiBaseUrl}/auth/refresh`, request);
  }

  logout(request: RefreshTokenRequest): Observable<void> {
    return this.httpClient.post<void>(`${this.environment.apiBaseUrl}/auth/logout`, request);
  }
}
