import { Component, computed, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';

import { AuthStateService } from '../../../core/auth/auth-state.service';
import {
  PendingReservationResponse,
  ReservationAvailability,
  ReservationResponse,
  ReservationTimeSlot,
  TargetAvailability
} from '../../../core/reservations/reservation.models';
import { ReservationService } from '../../../core/reservations/reservation.service';
import { TIME_SLOT_OPTIONS } from '../../../shared/constants/schedule-options';
import { formatDate, formatDateTime, formatEnum, resolveErrorMessage, toIsoDate } from '../../../shared/utils/page-helpers';
import { isMonitorOrAdminRole } from '../../../shared/utils/role-policies';
import { SectionCardComponent } from '../../../shared/ui/section-card.component';

interface ReservationSearchForm {
  reservationDate: FormControl<string>;
  timeSlot: FormControl<ReservationTimeSlot>;
  notes: FormControl<string>;
}

@Component({
  selector: 'app-reservations-page',
  imports: [ReactiveFormsModule, SectionCardComponent],
  templateUrl: './reservations-page.component.html',
  styleUrl: './reservations-page.component.scss'
})
export class ReservationsPageComponent {
  private readonly authState = inject(AuthStateService);
  private readonly reservationService = inject(ReservationService);

  protected readonly timeSlotOptions: readonly ReservationTimeSlot[] = TIME_SLOT_OPTIONS;
  protected readonly today = toIsoDate(new Date());
  protected readonly member = this.authState.member;
  protected readonly formatDate = formatDate;
  protected readonly formatDateTime = formatDateTime;
  protected readonly formatEnum = formatEnum;
  protected readonly isReviewer = computed(() => isMonitorOrAdminRole(this.member()?.roles));
  protected readonly reservationIntentLabel = computed(() =>
    this.isReviewer() ? 'La reserva se aprobará de inmediato.' : 'La reserva se enviará para revisión de monitoría o administración.'
  );
  protected readonly availability = signal<ReservationAvailability | null>(null);
  protected readonly pendingReservations = signal<PendingReservationResponse[]>([]);
  protected readonly latestReservation = signal<ReservationResponse | null>(null);
  protected readonly selectedTargetId = signal<number | null>(null);
  protected readonly isAvailabilityLoading = signal(false);
  protected readonly isReservationSubmitting = signal(false);
  protected readonly isPendingLoading = signal(false);
  protected readonly busyActionKey = signal<string | null>(null);
  protected readonly availabilityErrorMessage = signal<string | null>(null);
  protected readonly reservationErrorMessage = signal<string | null>(null);
  protected readonly pendingErrorMessage = signal<string | null>(null);
  protected readonly successMessage = signal<string | null>(null);
  protected readonly selectedTarget = computed(() =>
    this.availability()?.targets.find((target) => target.targetId === this.selectedTargetId()) ?? null
  );
  protected readonly form = new FormGroup<ReservationSearchForm>({
    reservationDate: new FormControl(this.today, {
      nonNullable: true,
      validators: [Validators.required]
    }),
    timeSlot: new FormControl<ReservationTimeSlot>('MORNING', {
      nonNullable: true,
      validators: [Validators.required]
    }),
    notes: new FormControl('', {
      nonNullable: true
    })
  });

  constructor() {
    void this.loadAvailability();

    if (this.isReviewer()) {
      void this.loadPendingReservations();
    }
  }

  protected async loadAvailability(): Promise<void> {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.isAvailabilityLoading.set(true);
    this.availabilityErrorMessage.set(null);

    try {
      const { reservationDate, timeSlot } = this.form.getRawValue();
      const availability = await this.reservationService.loadAvailability(reservationDate, timeSlot);
      const selectedSnapshot = availability.find((entry) => entry.timeSlot === timeSlot) ?? availability[0] ?? null;
      this.availability.set(selectedSnapshot);
      this.selectedTargetId.set(null);
    } catch (error) {
      this.availability.set(null);
      this.selectedTargetId.set(null);
      this.availabilityErrorMessage.set(resolveErrorMessage(error, { fallback: 'No se puede cargar la disponibilidad de reservas en este momento.' }));
    } finally {
      this.isAvailabilityLoading.set(false);
    }
  }

  protected selectTarget(target: TargetAvailability): void {
    if (!target.available || this.isReservationSubmitting()) {
      return;
    }

    this.selectedTargetId.set(target.targetId);
    this.reservationErrorMessage.set(null);
    this.successMessage.set(null);
  }

  protected async createReservation(): Promise<void> {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const selectedTarget = this.selectedTarget();
    if (!selectedTarget) {
      this.reservationErrorMessage.set('Selecciona una diana disponible antes de crear la reserva.');
      return;
    }

    this.isReservationSubmitting.set(true);
    this.reservationErrorMessage.set(null);
    this.successMessage.set(null);

    try {
      const { reservationDate, timeSlot, notes } = this.form.getRawValue();
      const reservation = await this.reservationService.createReservation({
        targetId: selectedTarget.targetId,
        reservationDate,
        timeSlot,
        notes: notes.trim() || null
      });

      this.latestReservation.set(reservation);
      this.successMessage.set(
        reservation.status === 'PENDING'
          ? 'La solicitud de reserva se envió correctamente y quedó pendiente de revisión.'
          : 'La reserva se creó correctamente y ya está aprobada.'
      );
      await this.loadAvailability();
      if (this.isReviewer()) {
        await this.loadPendingReservations();
      }
    } catch (error) {
      this.reservationErrorMessage.set(resolveErrorMessage(error, { fallback: 'No se puede crear la reserva en este momento.' }));
    } finally {
      this.isReservationSubmitting.set(false);
    }
  }

  protected async loadPendingReservations(): Promise<void> {
    if (!this.isReviewer()) {
      return;
    }

    this.isPendingLoading.set(true);
    this.pendingErrorMessage.set(null);

    try {
      const pendingReservations = await this.reservationService.loadPendingReservations();
      this.pendingReservations.set(pendingReservations);
    } catch (error) {
      this.pendingReservations.set([]);
      this.pendingErrorMessage.set(resolveErrorMessage(error, { fallback: 'No se pueden cargar las reservas pendientes en este momento.' }));
    } finally {
      this.isPendingLoading.set(false);
    }
  }

  protected async approveReservation(reservationId: number): Promise<void> {
    await this.runReservationAction(`approve-${reservationId}`, () => this.reservationService.approveReservation(reservationId), 'La reserva se aprobó correctamente.');
  }

  protected async rejectReservation(reservationId: number): Promise<void> {
    await this.runReservationAction(`reject-${reservationId}`, () => this.reservationService.rejectReservation(reservationId), 'La reserva se rechazó correctamente.');
  }

  protected async cancelReservation(reservationId: number): Promise<void> {
    await this.runReservationAction(`cancel-${reservationId}`, () => this.reservationService.cancelReservation(reservationId), 'La reserva se canceló correctamente.');
  }

  protected isBusy(action: string, reservationId: number): boolean {
    return this.busyActionKey() === `${action}-${reservationId}`;
  }

  protected canCancelReservation(reservation: ReservationResponse | null): boolean {
    return reservation?.status === 'PENDING' || reservation?.status === 'APPROVED';
  }

  protected canReviewerCancelAvailability(target: TargetAvailability): boolean {
    return this.isReviewer() && !target.available && target.reservationId !== null;
  }

  private async runReservationAction(
    actionKey: string,
    action: () => Promise<ReservationResponse>,
    successMessage: string
  ): Promise<void> {
    this.busyActionKey.set(actionKey);
    this.reservationErrorMessage.set(null);
    this.pendingErrorMessage.set(null);
    this.successMessage.set(null);

    try {
      const reservation = await action();
      this.latestReservation.set(reservation);
      this.successMessage.set(successMessage);
      await this.loadAvailability();
      if (this.isReviewer()) {
        await this.loadPendingReservations();
      }
    } catch (error) {
      this.reservationErrorMessage.set(resolveErrorMessage(error, { fallback: 'No se puede actualizar la reserva en este momento.' }));
    } finally {
      this.busyActionKey.set(null);
    }
  }
}
