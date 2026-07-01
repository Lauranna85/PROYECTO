import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { vi } from 'vitest';

import { AdminService } from '../../../core/admin/admin.service';
import { AdminDashboardPageComponent } from './admin-dashboard-page.component';

describe('AdminDashboardPageComponent', () => {
  const getMemberDirectorySummary = vi.fn();
  const listReservations = vi.fn();
  const listPendingMemberRequests = vi.fn();

  beforeEach(() => {
    getMemberDirectorySummary.mockResolvedValue({ totalMembers: 1, activeMembers: 1 });
    listReservations.mockResolvedValue([{ reservationId: 44, status: 'PENDING' }]);
    listPendingMemberRequests.mockResolvedValue([{ id: 21 }]);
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
            getMemberDirectorySummary,
            listReservations,
            listPendingMemberRequests
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AdminDashboardPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const text = fixture.nativeElement.textContent;
    expect(text).toContain('Directorio de miembros');
    expect(text).toContain('Reservas por fecha');
    expect(text).toContain('Aprobaciones pendientes de miembros');
    expect(text).not.toContain('Administración de campeonatos');
    expect(text).toContain('Acceso operativo complementario');
    expect(text).toContain('Revisión operativa de reservas');
    expect(text).not.toContain('Revisión operativa de clases');
  });

  it('uses the pending requests list as the source of truth for altas pendientes', async () => {
    getMemberDirectorySummary.mockResolvedValue({ totalMembers: 6, activeMembers: 4 });
    listReservations.mockResolvedValue([{ reservationId: 44, status: 'PENDING' }]);
    listPendingMemberRequests.mockResolvedValue([{ id: 21 }, { id: 22 }]);

    await TestBed.configureTestingModule({
      imports: [AdminDashboardPageComponent],
      providers: [
        provideRouter([]),
        {
          provide: AdminService,
          useValue: {
            getMemberDirectorySummary,
            listReservations,
            listPendingMemberRequests
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AdminDashboardPageComponent);
    const component = fixture.componentInstance as unknown as {
      loadWorkspaceSnapshot: () => Promise<void>;
      overviewCards: () => Array<{ label: string; value: number }>;
    };

    fixture.detectChanges();
    await fixture.whenStable();
    await component.loadWorkspaceSnapshot();
    fixture.detectChanges();

    const pendingCard = component.overviewCards().find((card) => card.label === 'Altas pendientes');

    expect(pendingCard?.value).toBe(2);
  });
});
