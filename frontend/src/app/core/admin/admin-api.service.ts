import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { APP_ENVIRONMENT } from '../config/app-environment.token';
import { AdminMemberSummary, AdminReservationSummary, MemberRequestDecisionResponse, PendingMemberRequest } from './admin.models';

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

  listReservations(): Observable<AdminReservationSummary[]> {
    return this.httpClient.get<AdminReservationSummary[]>(`${this.environment.apiBaseUrl}/admin/reservations`);
  }

  approveMemberRequest(memberId: number): Observable<MemberRequestDecisionResponse> {
    return this.httpClient.post<MemberRequestDecisionResponse>(`${this.environment.apiBaseUrl}/admin/member-requests/${memberId}/approve`, {});
  }

  rejectMemberRequest(memberId: number): Observable<MemberRequestDecisionResponse> {
    return this.httpClient.post<MemberRequestDecisionResponse>(`${this.environment.apiBaseUrl}/admin/member-requests/${memberId}/reject`, {});
  }
}
