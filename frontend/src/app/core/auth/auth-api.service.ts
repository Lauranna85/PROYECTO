import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { APP_ENVIRONMENT } from '../config/app-environment.token';
import { AuthResponse, LoginCredentials, MemberProfile } from './auth.models';

@Injectable({ providedIn: 'root' })
export class AuthApiService {
  private readonly httpClient = inject(HttpClient);
  private readonly environment = inject(APP_ENVIRONMENT);

  login(credentials: LoginCredentials): Observable<AuthResponse> {
    return this.httpClient.post<AuthResponse>(`${this.environment.apiBaseUrl}/auth/login`, credentials);
  }

  getCurrentMember(): Observable<MemberProfile> {
    return this.httpClient.get<MemberProfile>(`${this.environment.apiBaseUrl}/members/me`);
  }
}
