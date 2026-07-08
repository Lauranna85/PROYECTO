import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { APP_ENVIRONMENT } from '../config/app-environment.token';
import {
  AdminFataSyncResponse,
  AdminMemberActionResponse,
  AdminMemberDirectorySummary,
  AdminMemberSummary,
  AdminUpdateMemberRequest,
  AdminReservationSummary,
  MemberRequestDecisionResponse,
  PendingMemberRequest
} from './admin.models';

@Injectable({ providedIn: 'root' })
export class AdminApiService {
  private readonly httpClient = inject(HttpClient);
  private readonly environment = inject(APP_ENVIRONMENT);

  listPendingMemberRequests(): Observable<PendingMemberRequest[]> {
    return this.httpClient.get<PendingMemberRequest[]>(`${this.environment.apiBaseUrl}/admin/member-requests/pending`);
  }

  listMembers(query?: string): Observable<AdminMemberSummary[]> {
    let params = new HttpParams();

    if (query?.trim()) {
      params = params.set('q', query.trim());
    }

    return this.httpClient.get<AdminMemberSummary[]>(`${this.environment.apiBaseUrl}/members`, { params });
  }

  updateMember(memberId: number, request: AdminUpdateMemberRequest): Observable<AdminMemberSummary> {
    return this.httpClient.put<AdminMemberSummary>(`${this.environment.apiBaseUrl}/admin/members/${memberId}`, request);
  }

  deleteMember(memberId: number): Observable<AdminMemberActionResponse> {
    return this.httpClient.delete<AdminMemberActionResponse>(`${this.environment.apiBaseUrl}/admin/members/${memberId}`);
  }

  getMemberDirectorySummary(): Observable<AdminMemberDirectorySummary> {
    return this.httpClient.get<AdminMemberDirectorySummary>(`${this.environment.apiBaseUrl}/admin/members/summary`);
  }

  listReservations(): Observable<AdminReservationSummary[]> {
    return this.httpClient.get<AdminReservationSummary[]>(`${this.environment.apiBaseUrl}/admin/reservations`);
  }

  approveMemberRequest(memberId: number): Observable<MemberRequestDecisionResponse> {
    return this.httpClient.post<MemberRequestDecisionResponse>(`${this.environment.apiBaseUrl}/admin/member-requests/${memberId}/approve`, {});
  }

  rejectMemberRequest(memberId: number): Observable<MemberRequestDecisionResponse> {
    return this.httpClient.post<MemberRequestDecisionResponse>(`${this.environment.apiBaseUrl}/admin/member-requests/${memberId}/reject`, {});
  }

  syncFataSource(sourceCode: string): Observable<AdminFataSyncResponse> {
    return this.httpClient.post<AdminFataSyncResponse>(`${this.environment.apiBaseUrl}/admin/fata/sync/${sourceCode}`, {});
  }
}
