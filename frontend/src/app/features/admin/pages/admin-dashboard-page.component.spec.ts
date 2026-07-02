import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { vi } from 'vitest';

import { AdminService } from '../../../core/admin/admin.service';
import { AdminDashboardPageComponent } from './admin-dashboard-page.component';

describe('AdminDashboardPageComponent', () => {
  const listReservations = vi.fn();
  const listPendingMemberRequests = vi.fn();

  beforeEach(() => {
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
    expect(text).toContain('Reservas de diana');
    expect(text).toContain('Altas pendientes');
    expect(text).toContain('Revisar reservas');
    expect(text).not.toContain('Administración de campeonatos');
    expect(text).not.toContain('Directorio de miembros');
    expect(text).not.toContain('Acceso operativo complementario');
    expect(text).not.toContain('Los flujos cotidianos de aprobación o rechazo');
    expect(text).not.toContain('Seguimiento administrativo');
    expect(text).not.toContain('Panel esencial');
    expect(text).toContain('Actualizando panel...');
    expect(text).not.toContain('Revisión operativa de clases');
  });

  it('uses the pending requests list as the source of truth for altas pendientes', async () => {
    listReservations.mockResolvedValue([{ reservationId: 44, status: 'PENDING' }]);
    listPendingMemberRequests.mockResolvedValue([{ id: 21 }, { id: 22 }]);

    await TestBed.configureTestingModule({
      imports: [AdminDashboardPageComponent],
      providers: [
        provideRouter([]),
        {
          provide: AdminService,
          useValue: {
            listReservations,
            listPendingMemberRequests
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AdminDashboardPageComponent);
    const component = fixture.componentInstance as unknown as {
      loadWorkspaceSnapshot: () => Promise<void>;
      focusCards: () => Array<{ title: string; value: number }>;
    };

    fixture.detectChanges();
    await fixture.whenStable();
    await component.loadWorkspaceSnapshot();
    fixture.detectChanges();

    const pendingCard = component.focusCards().find((card) => card.title === 'Altas pendientes');

    expect(pendingCard?.value).toBe(2);
  });
});
