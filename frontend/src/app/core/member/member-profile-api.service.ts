import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { APP_ENVIRONMENT } from '../config/app-environment.token';
import { MemberProfile } from '../auth/auth.models';
import { UpdateMemberProfileRequest } from './member-profile.models';

@Injectable({ providedIn: 'root' })
export class MemberProfileApiService {
  private readonly httpClient = inject(HttpClient);
  private readonly environment = inject(APP_ENVIRONMENT);

  getCurrentMemberProfile(): Observable<MemberProfile> {
    return this.httpClient.get<MemberProfile>(`${this.environment.apiBaseUrl}/members/me`);
  }

  updateCurrentMemberProfile(request: UpdateMemberProfileRequest): Observable<MemberProfile> {
    return this.httpClient.put<MemberProfile>(`${this.environment.apiBaseUrl}/members/me`, request);
  }
}
