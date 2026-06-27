import { Injectable } from '@angular/core';
import { firstValueFrom } from 'rxjs';

import { ReservationApiService } from './reservation-api.service';
import {
  CreateReservationRequest,
  PendingReservationResponse,
  ReservationAvailability,
  ReservationResponse,
  ReservationTimeSlot
} from './reservation.models';

@Injectable({ providedIn: 'root' })
export class ReservationService {
  constructor(private readonly reservationApi: ReservationApiService) {}

  loadAvailability(date: string, timeSlot: ReservationTimeSlot): Promise<ReservationAvailability[]> {
    return firstValueFrom(this.reservationApi.getAvailability(date, timeSlot));
  }

  createReservation(request: CreateReservationRequest): Promise<ReservationResponse> {
    return firstValueFrom(this.reservationApi.createReservation(request));
  }

  loadPendingReservations(): Promise<PendingReservationResponse[]> {
    return firstValueFrom(this.reservationApi.getPendingReservations());
  }

  approveReservation(reservationId: number): Promise<ReservationResponse> {
    return firstValueFrom(this.reservationApi.approveReservation(reservationId));
  }

  rejectReservation(reservationId: number): Promise<ReservationResponse> {
    return firstValueFrom(this.reservationApi.rejectReservation(reservationId));
  }

  cancelReservation(reservationId: number): Promise<ReservationResponse> {
    return firstValueFrom(this.reservationApi.cancelReservation(reservationId));
  }
}
