import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

import { AdminService } from '../../../core/admin/admin.service';
import { SectionCardComponent } from '../../../shared/ui/section-card.component';

interface AdminFocusCard {
  title: string;
  route: string;
  actionLabel: string;
  tone: 'green' | 'crimson';
  value: number;
}

@Component({
  selector: 'app-admin-dashboard-page',
  imports: [RouterLink, SectionCardComponent],
  templateUrl: './admin-dashboard-page.component.html',
  styleUrl: './admin-dashboard-page.component.scss'
})
export class AdminDashboardPageComponent implements OnInit {
  private readonly adminService = inject(AdminService);

  protected readonly pendingMemberRequests = signal(0);
  protected readonly reservationStatusTotals = signal<Record<string, number>>({});
  protected readonly isLoading = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly pendingReservations = computed(() => this.reservationStatusTotals()['PENDING'] ?? 0);
  protected readonly focusCards = computed<readonly AdminFocusCard[]>(() => [
    {
      title: 'Altas pendientes',
      route: '/admin/member-requests',
      actionLabel: 'Abrir aprobaciones',
      tone: 'green',
      value: this.pendingMemberRequests()
    },
    {
      title: 'Reservas de diana',
      route: '/admin/reservations',
      actionLabel: 'Revisar reservas',
      tone: 'crimson',
      value: this.pendingReservations()
    }
  ]);

  async ngOnInit(): Promise<void> {
    await this.loadWorkspaceSnapshot();
  }

  protected async loadWorkspaceSnapshot(): Promise<void> {
    this.isLoading.set(true);
    this.errorMessage.set(null);

    try {
      const [reservations, pendingRequests] = await Promise.all([
        this.adminService.listReservations(),
        this.adminService.listPendingMemberRequests()
      ]);

      this.pendingMemberRequests.set(pendingRequests.length);
      this.reservationStatusTotals.set(
        reservations.reduce<Record<string, number>>((accumulator, reservation) => {
          accumulator[reservation.status] = (accumulator[reservation.status] ?? 0) + 1;
          return accumulator;
        }, {})
      );
    } catch {
      this.errorMessage.set('No se puede cargar el panel de administración en este momento.');
      this.pendingMemberRequests.set(0);
      this.reservationStatusTotals.set({});
    } finally {
      this.isLoading.set(false);
    }
  }
}
