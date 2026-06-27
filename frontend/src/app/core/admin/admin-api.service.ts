import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { APP_ENVIRONMENT } from '../config/app-environment.token';
import { MemberRequestDecisionResponse, PendingMemberRequest } from './admin.models';

@Injectable({ providedIn: 'root' })
export class AdminApiService {
  private readonly httpClient = inject(HttpClient);
  private readonly environment = inject(APP_ENVIRONMENT);

  listPendingMemberRequests(): Observable<PendingMemberRequest[]> {
    return this.httpClient.get<PendingMemberRequest[]>(`${this.environment.apiBaseUrl}/admin/member-requests/pending`);
  }

  approveMemberRequest(memberId: number): Observable<MemberRequestDecisionResponse> {
    return this.httpClient.post<MemberRequestDecisionResponse>(`${this.environment.apiBaseUrl}/admin/member-requests/${memberId}/approve`, {});
  }

  rejectMemberRequest(memberId: number): Observable<MemberRequestDecisionResponse> {
    return this.httpClient.post<MemberRequestDecisionResponse>(`${this.environment.apiBaseUrl}/admin/member-requests/${memberId}/reject`, {});
  }
}
