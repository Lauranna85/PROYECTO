import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

import { AdminService } from '../../../core/admin/admin.service';
import { AdminReservationSummary } from '../../../core/admin/admin.models';
import { formatDate, formatDateTime, formatEnum, resolveErrorMessage } from '../../../shared/utils/page-helpers';
import { SectionCardComponent } from '../../../shared/ui/section-card.component';

@Component({
  selector: 'app-admin-reservations-page',
  imports: [RouterLink, SectionCardComponent],
  templateUrl: './admin-reservations-page.component.html',
  styleUrl: './admin-reservations-page.component.scss'
})
export class AdminReservationsPageComponent implements OnInit {
  private readonly adminService = inject(AdminService);

  protected readonly reservations = signal<AdminReservationSummary[]>([]);
  protected readonly isLoading = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly formatDate = formatDate;
  protected readonly formatDateTime = formatDateTime;
  protected readonly formatEnum = formatEnum;
  protected readonly totals = computed(() => ({
    total: this.reservations().length,
    pending: this.reservations().filter((reservation) => reservation.status === 'PENDING').length,
    approved: this.reservations().filter((reservation) => reservation.status === 'APPROVED').length,
    cancelled: this.reservations().filter((reservation) => reservation.status === 'CANCELLED').length
  }));

  ngOnInit(): void {
    void this.loadReservations();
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
}
