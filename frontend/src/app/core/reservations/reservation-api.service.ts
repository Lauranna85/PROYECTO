import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { APP_ENVIRONMENT } from '../config/app-environment.token';
import {
  CreateReservationRequest,
  PendingReservationResponse,
  ReservationAvailability,
  ReservationResponse,
  ReservationTimeSlot
} from './reservation.models';

@Injectable({ providedIn: 'root' })
export class ReservationApiService {
  private readonly httpClient = inject(HttpClient);
  private readonly environment = inject(APP_ENVIRONMENT);

  getAvailability(date: string, timeSlot: ReservationTimeSlot): Observable<ReservationAvailability[]> {
    const params = new HttpParams().set('date', date).set('timeSlot', timeSlot);
    return this.httpClient.get<ReservationAvailability[]>(`${this.environment.apiBaseUrl}/reservations/availability`, { params });
  }

  createReservation(request: CreateReservationRequest): Observable<ReservationResponse> {
    return this.httpClient.post<ReservationResponse>(`${this.environment.apiBaseUrl}/reservations`, request);
  }

  getPendingReservations(): Observable<PendingReservationResponse[]> {
    return this.httpClient.get<PendingReservationResponse[]>(`${this.environment.apiBaseUrl}/reservations/pending`);
  }

  approveReservation(reservationId: number): Observable<ReservationResponse> {
    return this.httpClient.post<ReservationResponse>(`${this.environment.apiBaseUrl}/reservations/${reservationId}/approve`, {});
  }

  rejectReservation(reservationId: number): Observable<ReservationResponse> {
    return this.httpClient.post<ReservationResponse>(`${this.environment.apiBaseUrl}/reservations/${reservationId}/reject`, {});
  }

  cancelReservation(reservationId: number): Observable<ReservationResponse> {
    return this.httpClient.post<ReservationResponse>(`${this.environment.apiBaseUrl}/reservations/${reservationId}/cancel`, {});
  }
}
