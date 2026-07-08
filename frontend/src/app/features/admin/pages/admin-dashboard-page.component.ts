import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

import { FataSourceSummary } from '../../../core/fata/fata.models';
import { FataService } from '../../../core/fata/fata.service';
import { formatFataSourceLabel } from '../../../core/fata/fata-source-labels';
import { AdminMemberDirectorySummary } from '../../../core/admin/admin.models';
import { AdminService } from '../../../core/admin/admin.service';
import { SectionCardComponent } from '../../../shared/ui/section-card.component';

interface AdminMetricCard {
  title: string;
  value: number;
  accent: string;
  detail: string;
  progress: number;
}

interface AdminQuickAction {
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
  private readonly fataService = inject(FataService);

  protected readonly memberSummary = signal<AdminMemberDirectorySummary>({ totalMembers: 0, activeMembers: 0, disabledMembers: 0 });
  protected readonly pendingMemberRequests = signal(0);
  protected readonly reservationStatusTotals = signal<Record<string, number>>({});
  protected readonly isLoading = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly fataSources = signal<FataSourceSummary[]>([]);
  protected readonly isFataLoading = signal(false);
  protected readonly syncingSourceCode = signal<string | null>(null);
  protected readonly fataErrorMessage = signal<string | null>(null);
  protected readonly fataSuccessMessage = signal<string | null>(null);
  protected readonly pendingReservations = computed(() => this.reservationStatusTotals()['PENDING'] ?? 0);
  protected readonly clubMembers = computed(() => this.memberSummary().totalMembers);
  protected readonly syncableFataSources = computed(() =>
    this.fataSources().filter((source) => source.active && source.syncSupported)
  );
  protected readonly dashboardMetrics = computed<readonly AdminMetricCard[]>(() => {
    const summary = this.memberSummary();
    const totalClubMembers = this.clubMembers();
    const pendingRequests = this.pendingMemberRequests();
    const pendingReservations = this.pendingReservations();

    return [
      {
        title: 'Socios del club',
        value: totalClubMembers,
        accent: '#0f766e',
        detail: `${summary.activeMembers} activos y ${summary.disabledMembers} bajas registradas`,
        progress: this.calculateProgress(summary.activeMembers, totalClubMembers)
      },
      {
        title: 'Bajas',
        value: summary.disabledMembers,
        accent: '#b91c1c',
        detail: totalClubMembers > 0 ? `${this.calculatePercentage(summary.disabledMembers, totalClubMembers)}% del histórico total` : 'Sin bajas registradas',
        progress: this.calculateProgress(summary.disabledMembers, totalClubMembers)
      },
      {
        title: 'Altas pendientes',
        value: pendingRequests,
        accent: '#2563eb',
        detail: pendingRequests === 1 ? '1 revisión administrativa pendiente' : `${pendingRequests} revisiones administrativas pendientes`,
        progress: this.calculateProgress(pendingRequests, totalClubMembers || pendingRequests)
      },
      {
        title: 'Reservas pendientes',
        value: pendingReservations,
        accent: '#7c3aed',
        detail: pendingReservations === 1 ? '1 reserva pendiente de decisión' : `${pendingReservations} reservas pendientes de decisión`,
        progress: this.calculateProgress(pendingReservations, Math.max(pendingReservations, 1))
      }
    ];
  });
  protected readonly quickActions = computed<readonly AdminQuickAction[]>(() => [
    {
      title: 'Altas pendientes',
      route: '/admin/member-requests',
      actionLabel: 'Abrir aprobaciones',
      tone: 'green',
      value: this.pendingMemberRequests()
    }
  ]);

  async ngOnInit(): Promise<void> {
    await Promise.all([this.loadWorkspaceSnapshot(), this.loadFataSources()]);
  }

  protected async loadWorkspaceSnapshot(): Promise<void> {
    this.isLoading.set(true);
    this.errorMessage.set(null);

    try {
      const [reservations, pendingRequests, memberSummary] = await Promise.all([
        this.adminService.listReservations(),
        this.adminService.listPendingMemberRequests(),
        this.adminService.getMemberDirectorySummary()
      ]);

      this.memberSummary.set(memberSummary);
      this.pendingMemberRequests.set(pendingRequests.length);
      this.reservationStatusTotals.set(
        reservations.reduce<Record<string, number>>((accumulator, reservation) => {
          accumulator[reservation.status] = (accumulator[reservation.status] ?? 0) + 1;
          return accumulator;
        }, {})
      );
    } catch {
      this.errorMessage.set('No se puede cargar el panel de administración en este momento.');
      this.memberSummary.set({ totalMembers: 0, activeMembers: 0, disabledMembers: 0 });
      this.pendingMemberRequests.set(0);
      this.reservationStatusTotals.set({});
    } finally {
      this.isLoading.set(false);
    }
  }

  protected async refreshDashboard(): Promise<void> {
    await Promise.all([this.loadWorkspaceSnapshot(), this.loadFataSources()]);
  }

  protected formatFataSourceLabel(sourceCode: string): string {
    return formatFataSourceLabel(sourceCode);
  }

  protected buildSyncStatus(source: FataSourceSummary): string {
    if (source.latestSyncFinishedAt) {
      return `Última sincronización: ${this.formatDateTime(source.latestSyncFinishedAt)}`;
    }

    if (source.latestSyncStartedAt) {
      return `Sincronización iniciada: ${this.formatDateTime(source.latestSyncStartedAt)}`;
    }

    return 'Sin historial de sincronización disponible.';
  }

  protected buildEntriesSummary(source: FataSourceSummary): string {
    if (source.latestEntryCount === null) {
      return 'Entradas importadas pendientes de registro.';
    }

    return source.latestEntryCount === 1
      ? '1 entrada importada en la última sincronización.'
      : `${source.latestEntryCount} entradas importadas en la última sincronización.`;
  }

  protected async syncFataSource(sourceCode: string): Promise<void> {
    this.syncingSourceCode.set(sourceCode);
    this.fataErrorMessage.set(null);
    this.fataSuccessMessage.set(null);

    try {
      const response = await this.adminService.syncFataSource(sourceCode);
      this.fataSuccessMessage.set(
        `Sincronización completada para ${this.formatFataSourceLabel(sourceCode)} con ${response.entriesImported} entradas importadas.`
      );
    } catch {
      this.fataErrorMessage.set('No se pudo lanzar la sincronización manual de FATA.');
    } finally {
      this.syncingSourceCode.set(null);
      await this.loadFataSources();
    }
  }

  protected buildMetricTrack(progress: number, accent: string): string {
    return `conic-gradient(${accent} 0deg ${progress * 3.6}deg, #e2e8f0 ${progress * 3.6}deg 360deg)`;
  }

  private async loadFataSources(): Promise<void> {
    this.isFataLoading.set(true);
    this.fataErrorMessage.set(null);

    try {
      this.fataSources.set(await this.fataService.listSources());
    } catch {
      this.fataSources.set([]);
      this.fataErrorMessage.set('No se puede cargar el estado de sincronización de FATA ahora mismo.');
    } finally {
      this.isFataLoading.set(false);
    }
  }

  private formatDateTime(value: string): string {
    return new Intl.DateTimeFormat('es-ES', {
      dateStyle: 'short',
      timeStyle: 'short'
    }).format(new Date(value));
  }

  private calculateProgress(value: number, total: number): number {
    if (total <= 0) {
      return value > 0 ? 100 : 0;
    }

    return Math.max(0, Math.min(100, Math.round((value / total) * 100)));
  }

  private calculatePercentage(value: number, total: number): number {
    if (total <= 0) {
      return 0;
    }

    return Math.round((value / total) * 100);
  }
}
