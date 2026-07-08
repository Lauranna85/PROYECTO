import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { vi } from 'vitest';

import { AdminService } from '../../../core/admin/admin.service';
import { FataService } from '../../../core/fata/fata.service';
import { AdminDashboardPageComponent } from './admin-dashboard-page.component';

describe('AdminDashboardPageComponent', () => {
  const listReservations = vi.fn();
  const listPendingMemberRequests = vi.fn();
  const getMemberDirectorySummary = vi.fn();
  const syncFataSource = vi.fn();
  const listSources = vi.fn();

  beforeEach(() => {
    listReservations.mockResolvedValue([{ reservationId: 44, status: 'PENDING' }]);
    listPendingMemberRequests.mockResolvedValue([{ id: 21 }]);
    getMemberDirectorySummary.mockResolvedValue({ totalMembers: 18, activeMembers: 15, disabledMembers: 3 });
    syncFataSource.mockResolvedValue({ entriesImported: 24 });
    listSources.mockResolvedValue([
      {
        sourceCode: 'FATA_SALA_2025_2026',
        sourceUrl: 'https://resultados.fatarco.es/2026/raus.php',
        active: true,
        syncSupported: true,
        latestSyncStatus: 'SUCCEEDED',
        latestSyncStartedAt: '2026-07-08T10:00:00',
        latestSyncFinishedAt: '2026-07-08T10:02:00',
        latestEntryCount: 24
      }
    ]);
  });

  afterEach(() => {
    TestBed.resetTestingModule();
    vi.clearAllMocks();
  });

  it('renders coherent admin entry points', async () => {
    await TestBed.configureTestingModule({
      imports: [AdminDashboardPageComponent],
      providers: [
        provideRouter([]),
        {
          provide: AdminService,
          useValue: {
            listReservations,
            listPendingMemberRequests,
            getMemberDirectorySummary,
            syncFataSource
          }
        },
        {
          provide: FataService,
          useValue: {
            listSources
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AdminDashboardPageComponent);
    const component = fixture.componentInstance as unknown as {
      loadWorkspaceSnapshot: () => Promise<void>;
    };

    fixture.detectChanges();
    await fixture.whenStable();
    await component.loadWorkspaceSnapshot();
    fixture.detectChanges();

    const text = fixture.nativeElement.textContent;
    expect(text).toContain('Altas pendientes');
    expect(text).toContain('Socios del club');
    expect(text).toContain('Bajas');
    expect(text).toContain('18');
    expect(text).toContain('Actualizar panel');
    expect(text).toContain('Fuentes FATA');
    expect(text).toContain('Sincronizar ahora');
    expect(text).not.toContain('Administración de campeonatos');
    expect(text).not.toContain('Directorio de miembros');
    expect(text).not.toContain('Acceso operativo complementario');
    expect(text).not.toContain('Los flujos cotidianos de aprobación o rechazo');
    expect(text).not.toContain('Seguimiento administrativo');
    expect(text).not.toContain('Panel esencial');
    expect(text).not.toContain('Revisión operativa de clases');
  });

  it('uses the pending requests list as the source of truth for altas pendientes', async () => {
    listReservations.mockResolvedValue([{ reservationId: 44, status: 'PENDING' }]);
    listPendingMemberRequests.mockResolvedValue([{ id: 21 }, { id: 22 }]);
    getMemberDirectorySummary.mockResolvedValue({ totalMembers: 18, activeMembers: 15, disabledMembers: 3 });

    await TestBed.configureTestingModule({
      imports: [AdminDashboardPageComponent],
      providers: [
        provideRouter([]),
        {
          provide: AdminService,
          useValue: {
            listReservations,
            listPendingMemberRequests,
            getMemberDirectorySummary,
            syncFataSource
          }
        },
        {
          provide: FataService,
          useValue: {
            listSources
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AdminDashboardPageComponent);
    const component = fixture.componentInstance as unknown as {
      loadWorkspaceSnapshot: () => Promise<void>;
      quickActions: () => Array<{ title: string; value: number }>;
    };

    fixture.detectChanges();
    await fixture.whenStable();
    await component.loadWorkspaceSnapshot();
    fixture.detectChanges();

    const pendingCard = component.quickActions().find((card) => card.title === 'Altas pendientes');

    expect(pendingCard?.value).toBe(2);
  });

  it('uses backend totalMembers directly for the socios metric', async () => {
    getMemberDirectorySummary.mockResolvedValue({ totalMembers: 18, activeMembers: 15, disabledMembers: 3 });

    await TestBed.configureTestingModule({
      imports: [AdminDashboardPageComponent],
      providers: [
        provideRouter([]),
        {
          provide: AdminService,
          useValue: {
            listReservations,
            listPendingMemberRequests,
            getMemberDirectorySummary,
            syncFataSource
          }
        },
        {
          provide: FataService,
          useValue: {
            listSources
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AdminDashboardPageComponent);
    const component = fixture.componentInstance as unknown as {
      loadWorkspaceSnapshot: () => Promise<void>;
      dashboardMetrics: () => Array<{ title: string; value: number }>;
    };

    fixture.detectChanges();
    await fixture.whenStable();
    await component.loadWorkspaceSnapshot();
    fixture.detectChanges();

    const clubMembersMetric = component.dashboardMetrics().find((metric) => metric.title === 'Socios del club');

    expect(clubMembersMetric?.value).toBe(18);
  });

  it('renders FATA sync controls in the dashboard content area', async () => {
    await TestBed.configureTestingModule({
      imports: [AdminDashboardPageComponent],
      providers: [
        provideRouter([]),
        {
          provide: AdminService,
          useValue: {
            listReservations,
            listPendingMemberRequests,
            getMemberDirectorySummary,
            syncFataSource
          }
        },
        {
          provide: FataService,
          useValue: {
            listSources
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AdminDashboardPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('#admin-sync-panel')).not.toBeNull();
    expect(fixture.nativeElement.textContent).toContain('Fuentes FATA');
    expect(fixture.nativeElement.textContent).toContain('Sincronizar ahora');
  });

  it('keeps manual sync working from the dashboard panel', async () => {
    await TestBed.configureTestingModule({
      imports: [AdminDashboardPageComponent],
      providers: [
        provideRouter([]),
        {
          provide: AdminService,
          useValue: {
            listReservations,
            listPendingMemberRequests,
            getMemberDirectorySummary,
            syncFataSource
          }
        },
        {
          provide: FataService,
          useValue: {
            listSources
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AdminDashboardPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const button = fixture.nativeElement.querySelector('.sync-card__action') as HTMLButtonElement | null;

    button?.click();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(syncFataSource).toHaveBeenCalledWith('FATA_SALA_2025_2026');
    expect(fixture.nativeElement.textContent).toContain('Sincronización completada');
  });
});
