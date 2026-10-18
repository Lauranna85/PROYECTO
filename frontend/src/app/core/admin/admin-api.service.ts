import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { APP_ENVIRONMENT } from '../config/app-environment.token';
import {
  AdminCreateFataSourceRequest,
  AdminFataSourceSummary,
  AdminFataSyncResponse,
  AdminTrainingClassDeletionResponse,
  AdminTrainingClassSummary,
  AdminMemberActionResponse,
  AdminMemberDirectorySummary,
  AdminMemberDirectoryPage,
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

  listMembers(query?: string, page = 0): Observable<AdminMemberDirectoryPage> {
    let params = new HttpParams().set('page', page);

    if (query?.trim()) {
      params = params.set('q', query.trim());
    }

    return this.httpClient.get<AdminMemberDirectoryPage>(`${this.environment.apiBaseUrl}/members`, { params });
  }

  updateMember(memberId: number, request: AdminUpdateMemberRequest): Observable<AdminMemberSummary> {
    return this.httpClient.put<AdminMemberSummary>(`${this.environment.apiBaseUrl}/admin/members/${memberId}`, request);
  }

  disableMember(memberId: number): Observable<AdminMemberActionResponse> {
    return this.httpClient.delete<AdminMemberActionResponse>(`${this.environment.apiBaseUrl}/admin/members/${memberId}`);
  }

  getMemberDirectorySummary(): Observable<AdminMemberDirectorySummary> {
    return this.httpClient.get<AdminMemberDirectorySummary>(`${this.environment.apiBaseUrl}/admin/members/summary`);
  }

  listReservations(): Observable<AdminReservationSummary[]> {
    return this.httpClient.get<AdminReservationSummary[]>(`${this.environment.apiBaseUrl}/admin/reservations`);
  }

  listTrainingClasses(date: string): Observable<AdminTrainingClassSummary[]> {
    return this.httpClient.get<AdminTrainingClassSummary[]>(`${this.environment.apiBaseUrl}/admin/classes`, {
      params: new HttpParams().set('date', date)
    });
  }

  deleteTrainingClass(classId: number): Observable<AdminTrainingClassDeletionResponse> {
    return this.httpClient.delete<AdminTrainingClassDeletionResponse>(`${this.environment.apiBaseUrl}/admin/classes/${classId}`);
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

  listFataSources(): Observable<AdminFataSourceSummary[]> {
    return this.httpClient.get<AdminFataSourceSummary[]>(`${this.environment.apiBaseUrl}/admin/fata/sources`);
  }

  createFataSource(request: AdminCreateFataSourceRequest): Observable<AdminFataSourceSummary> {
    return this.httpClient.post<AdminFataSourceSummary>(`${this.environment.apiBaseUrl}/admin/fata/sources`, request);
  }

  updateFataSourceActivation(sourceCode: string, active: boolean): Observable<AdminFataSourceSummary> {
    return this.httpClient.patch<AdminFataSourceSummary>(`${this.environment.apiBaseUrl}/admin/fata/sources/${sourceCode}/activation`, {
      active
    });
  }
}
