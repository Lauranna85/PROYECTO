import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

import { AdminService } from '../../../core/admin/admin.service';
import { SectionCardComponent } from '../../../shared/ui/section-card.component';

interface AdminEntryCard {
  title: string;
  description: string;
  route: string;
  actionLabel: string;
  badge: string;
}

@Component({
  selector: 'app-admin-dashboard-page',
  imports: [RouterLink, SectionCardComponent],
  templateUrl: './admin-dashboard-page.component.html',
  styleUrl: './admin-dashboard-page.component.scss'
})
export class AdminDashboardPageComponent implements OnInit {
  private readonly adminService = inject(AdminService);

  protected readonly totalMembers = signal(0);
  protected readonly totalReservations = signal(0);
  protected readonly pendingMemberRequests = signal(0);
  protected readonly reservationStatusTotals = signal<Record<string, number>>({});
  protected readonly isLoading = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly pendingReservations = computed(() => this.reservationStatusTotals()['PENDING'] ?? 0);
  protected readonly overviewCards = computed(() => [
    { label: 'Miembros visibles', value: this.totalMembers(), tone: 'violet' },
    { label: 'Reservas registradas', value: this.totalReservations(), tone: 'gold' },
    { label: 'Altas pendientes', value: this.pendingMemberRequests(), tone: 'green' },
    { label: 'Reservas pendientes', value: this.pendingReservations(), tone: 'crimson' }
  ]);
  protected readonly managementCards: readonly AdminEntryCard[] = [
    {
      title: 'Directorio de miembros',
      description: 'Vista global con nombres, estado y datos base para ubicar rápidamente a cada persona del club.',
      route: '/admin/members',
      actionLabel: 'Abrir directorio',
      badge: 'Global'
    },
    {
      title: 'Reservas administrativas',
      description: 'Resumen global de reservas con nombres y estados para supervisar el panorama antes de derivar acciones al flujo operativo.',
      route: '/admin/reservations',
      actionLabel: 'Abrir reservas administrativas',
      badge: 'Control'
    },
    {
      title: 'Aprobaciones pendientes de miembros',
      description: 'Cola dedicada para altas pendientes con decisiones de aprobación o rechazo.',
      route: '/admin/member-requests',
      actionLabel: 'Abrir aprobaciones',
      badge: 'Pendientes'
    },
    {
      title: 'Administración de campeonatos',
      description: 'Acceso administrativo dedicado para crear campeonatos manualmente y actualizar resultados.',
      route: '/admin/championships',
      actionLabel: 'Abrir campeonatos',
      badge: 'Competición'
    }
  ];
  protected readonly operationalHandoffs: readonly AdminEntryCard[] = [
    {
      title: 'Revisión operativa de reservas',
      description: 'Los flujos cotidianos de aprobación o rechazo siguen viviendo en la pantalla operativa de reservas.',
      route: '/reservations',
      actionLabel: 'Ir a reservas operativas',
      badge: 'Monitoría'
    },
    {
      title: 'Revisión operativa de clases',
      description: 'Las clases y sus inscripciones pendientes permanecen en entrenamiento para no mezclar trabajo administrativo con monitoría.',
      route: '/classes',
      actionLabel: 'Ir a entrenamiento',
      badge: 'Monitoría'
    }
  ];

  async ngOnInit(): Promise<void> {
    await this.loadWorkspaceSnapshot();
  }

  protected async loadWorkspaceSnapshot(): Promise<void> {
    this.isLoading.set(true);
    this.errorMessage.set(null);

    try {
      const [members, reservations, pendingRequests] = await Promise.all([
        this.adminService.listMembers(),
        this.adminService.listReservations(),
        this.adminService.listPendingMemberRequests()
      ]);

      this.totalMembers.set(members.length);
      this.totalReservations.set(reservations.length);
      this.pendingMemberRequests.set(pendingRequests.length);
      this.reservationStatusTotals.set(
        reservations.reduce<Record<string, number>>((accumulator, reservation) => {
          accumulator[reservation.status] = (accumulator[reservation.status] ?? 0) + 1;
          return accumulator;
        }, {})
      );
    } catch {
      this.errorMessage.set('No se puede cargar el panorama administrativo en este momento.');
      this.totalMembers.set(0);
      this.totalReservations.set(0);
      this.pendingMemberRequests.set(0);
      this.reservationStatusTotals.set({});
    } finally {
      this.isLoading.set(false);
    }
  }
}
