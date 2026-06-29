import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { APP_ENVIRONMENT } from '../config/app-environment.token';
import {
  CancelClassSessionRequest,
  ClassEnrollmentResponse,
  ClassSessionSummary,
  CreateClassSessionRequest,
  PendingClassEnrollment
} from './class.models';

@Injectable({ providedIn: 'root' })
export class ClassApiService {
  private readonly httpClient = inject(HttpClient);
  private readonly environment = inject(APP_ENVIRONMENT);

  listClasses(): Observable<ClassSessionSummary[]> {
    return this.httpClient.get<ClassSessionSummary[]>(`${this.environment.apiBaseUrl}/classes`);
  }

  createClassSession(request: CreateClassSessionRequest): Observable<ClassSessionSummary> {
    return this.httpClient.post<ClassSessionSummary>(`${this.environment.apiBaseUrl}/classes`, request);
  }

  cancelClassSession(classId: number, request: CancelClassSessionRequest): Observable<ClassSessionSummary> {
    return this.httpClient.post<ClassSessionSummary>(`${this.environment.apiBaseUrl}/classes/${classId}/cancel`, request);
  }

  enrollInClass(classId: number): Observable<ClassEnrollmentResponse> {
    return this.httpClient.post<ClassEnrollmentResponse>(`${this.environment.apiBaseUrl}/classes/${classId}/enrollments`, {});
  }

  getPendingEnrollments(): Observable<PendingClassEnrollment[]> {
    return this.httpClient.get<PendingClassEnrollment[]>(`${this.environment.apiBaseUrl}/classes/pending-enrollments`);
  }

  confirmEnrollment(classId: number, enrollmentId: number): Observable<ClassEnrollmentResponse> {
    return this.httpClient.post<ClassEnrollmentResponse>(
      `${this.environment.apiBaseUrl}/classes/${classId}/enrollments/${enrollmentId}/confirm`,
      {}
    );
  }

  rejectEnrollment(classId: number, enrollmentId: number): Observable<ClassEnrollmentResponse> {
    return this.httpClient.post<ClassEnrollmentResponse>(
      `${this.environment.apiBaseUrl}/classes/${classId}/enrollments/${enrollmentId}/reject`,
      {}
    );
  }
}
