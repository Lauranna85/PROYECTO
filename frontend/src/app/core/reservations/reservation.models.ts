export type ReservationTimeSlot = 'MORNING' | 'AFTERNOON';

export interface ReservationAvailability {
  reservationDate: string;
  timeSlot: ReservationTimeSlot;
  totalTargets: number;
  reservedCount: number;
  availableCount: number;
  hasCapacity: boolean;
}

export interface CreateReservationRequest {
  reservationDate: string;
  timeSlot: ReservationTimeSlot;
  notes: string | null;
}

export interface ReservationResponse {
  reservationId: number;
  memberId: number;
  targetId: number;
  targetCode: string;
  reservationDate: string;
  timeSlot: ReservationTimeSlot;
  status: string;
  requestType: string;
  approvedByMonitorId: number | null;
  approvedAt: string | null;
  notes: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface PendingReservationResponse {
  reservationId: number;
  memberId: number;
  targetId: number;
  targetCode: string;
  reservationDate: string;
  timeSlot: ReservationTimeSlot;
  requestType: string;
  notes: string | null;
  createdAt: string;
}
