import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

import { AdminService } from '../../../core/admin/admin.service';
import { AdminReservationSummary } from '../../../core/admin/admin.models';
import { formatDate, formatDateTime, formatEnum, resolveErrorMessage, toIsoDate } from '../../../shared/utils/page-helpers';
import { SectionCardComponent } from '../../../shared/ui/section-card.component';

const TIME_SLOT_ORDER: Record<string, number> = {
  MORNING: 0,
  AFTERNOON: 1
};

@Component({
  selector: 'app-admin-reservations-page',
  imports: [RouterLink, SectionCardComponent],
  templateUrl: './admin-reservations-page.component.html',
  styleUrl: './admin-reservations-page.component.scss'
})
export class AdminReservationsPageComponent implements OnInit {
  private readonly adminService = inject(AdminService);

  protected readonly reservations = signal<AdminReservationSummary[]>([]);
  protected readonly today = toIsoDate(new Date());
  protected readonly selectedDate = signal(this.today);
  protected readonly isLoading = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly formatDate = formatDate;
  protected readonly formatDateTime = formatDateTime;
  protected readonly formatEnum = formatEnum;
  protected readonly filteredReservations = computed(() =>
    [...this.reservations()]
      .filter((reservation) => reservation.reservationDate === this.selectedDate())
      .sort((left, right) => this.compareReservations(left, right))
  );
  protected readonly totals = computed(() => ({
    total: this.filteredReservations().length,
    pending: this.filteredReservations().filter((reservation) => reservation.status === 'PENDING').length,
    approved: this.filteredReservations().filter((reservation) => reservation.status === 'APPROVED').length,
    cancelled: this.filteredReservations().filter((reservation) => reservation.status === 'CANCELLED').length
  }));
  protected readonly selectedDateLabel = computed(() => this.formatDate(this.selectedDate(), 'Fecha no disponible'));

  ngOnInit(): void {
    void this.loadReservations();
  }

  protected updateSelectedDate(value: string): void {
    if (!value) {
      return;
    }

    this.selectedDate.set(value);
  }

  protected resetSelectedDate(): void {
    this.selectedDate.set(this.today);
  }

  protected async loadReservations(): Promise<void> {
    this.isLoading.set(true);
    this.errorMessage.set(null);

    try {
      this.reservations.set(await this.adminService.listReservations());
    } catch (error) {
      this.reservations.set([]);
      this.errorMessage.set(resolveErrorMessage(error, { fallback: 'No se puede cargar el resumen administrativo de reservas en este momento.' }));
    } finally {
      this.isLoading.set(false);
    }
  }

  private compareReservations(left: AdminReservationSummary, right: AdminReservationSummary): number {
    const slotDifference = (TIME_SLOT_ORDER[left.timeSlot] ?? Number.MAX_SAFE_INTEGER) - (TIME_SLOT_ORDER[right.timeSlot] ?? Number.MAX_SAFE_INTEGER);

    if (slotDifference !== 0) {
      return slotDifference;
    }

    return new Date(left.createdAt).getTime() - new Date(right.createdAt).getTime();
  }
}
