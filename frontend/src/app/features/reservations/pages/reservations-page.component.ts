import { Component, computed, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';

import { AuthStateService } from '../../../core/auth/auth-state.service';
import {
  PendingReservationResponse,
  ReservationAvailability,
  ReservationResponse,
  ReservationTimeSlot
} from '../../../core/reservations/reservation.models';
import { ReservationService } from '../../../core/reservations/reservation.service';
import { TIME_SLOT_OPTIONS } from '../../../shared/constants/schedule-options';
import { formatDate, formatDateTime, formatEnum, resolveErrorMessage, toIsoDate } from '../../../shared/utils/page-helpers';
import { isMonitorOrAdminRole } from '../../../shared/utils/role-policies';
import { SectionCardComponent } from '../../../shared/ui/section-card.component';

interface ReservationSearchForm {
  reservationDate: FormControl<string>;
  timeSlot: FormControl<ReservationTimeSlot>;
}

interface ReservationRequestForm {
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
  protected readonly isAvailabilityLoading = signal(false);
  protected readonly isReservationSubmitting = signal(false);
  protected readonly isPendingLoading = signal(false);
  protected readonly isReservationRequestOpen = signal(false);
  protected readonly busyActionKey = signal<string | null>(null);
  protected readonly availabilityErrorMessage = signal<string | null>(null);
  protected readonly reservationErrorMessage = signal<string | null>(null);
  protected readonly pendingErrorMessage = signal<string | null>(null);
  protected readonly successMessage = signal<string | null>(null);
  protected readonly hasCapacity = computed(() => this.availability()?.hasCapacity ?? false);
  protected readonly form = new FormGroup<ReservationSearchForm>({
    reservationDate: new FormControl(this.today, {
      nonNullable: true,
      validators: [Validators.required]
    }),
    timeSlot: new FormControl<ReservationTimeSlot>('MORNING', {
      nonNullable: true,
      validators: [Validators.required]
    })
  });
  protected readonly reservationRequestForm = new FormGroup<ReservationRequestForm>({
    notes: new FormControl('', {
      nonNullable: true
    })
  });

  constructor() {
    this.form.controls.reservationDate.valueChanges.subscribe(() => this.invalidateAvailabilitySnapshot());
    this.form.controls.timeSlot.valueChanges.subscribe(() => this.invalidateAvailabilitySnapshot());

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
      if (!this.matchesCurrentSelection(reservationDate, timeSlot)) {
        return;
      }

      const selectedSnapshot = availability.find((entry) => entry.timeSlot === timeSlot) ?? availability[0] ?? null;
      this.availability.set(selectedSnapshot);
    } catch (error) {
      this.availability.set(null);
      this.availabilityErrorMessage.set(resolveErrorMessage(error, { fallback: 'No se puede cargar la disponibilidad de reservas en este momento.' }));
    } finally {
      this.isAvailabilityLoading.set(false);
    }
  }

  protected openReservationRequest(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    if (!this.hasCapacity()) {
      this.reservationErrorMessage.set('No hay cupo disponible para la fecha y franja seleccionadas.');
      return;
    }

    this.reservationErrorMessage.set(null);
    this.isReservationRequestOpen.set(true);
  }

  protected closeReservationRequest(): void {
    if (this.isReservationSubmitting()) {
      return;
    }

    this.resetReservationRequest();
  }

  protected async createReservation(): Promise<void> {
    if (!this.isReservationRequestOpen()) {
      return;
    }

    this.isReservationSubmitting.set(true);
    this.reservationErrorMessage.set(null);
    this.successMessage.set(null);

    try {
      const { reservationDate, timeSlot } = this.form.getRawValue();
      const { notes } = this.reservationRequestForm.getRawValue();
      const reservation = await this.reservationService.createReservation({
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
      this.resetReservationRequest();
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

  private resetReservationRequest(): void {
    this.isReservationRequestOpen.set(false);
    this.reservationRequestForm.reset({ notes: '' });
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

  private invalidateAvailabilitySnapshot(): void {
    this.availability.set(null);
    this.availabilityErrorMessage.set(null);
    this.reservationErrorMessage.set(null);
    this.resetReservationRequest();
  }

  private matchesCurrentSelection(reservationDate: string, timeSlot: ReservationTimeSlot): boolean {
    const currentSelection = this.form.getRawValue();
    return currentSelection.reservationDate === reservationDate && currentSelection.timeSlot === timeSlot;
  }
}
