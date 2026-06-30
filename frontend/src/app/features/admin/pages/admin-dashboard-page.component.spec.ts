import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { vi } from 'vitest';

import { AdminService } from '../../../core/admin/admin.service';
import { AdminDashboardPageComponent } from './admin-dashboard-page.component';

describe('AdminDashboardPageComponent', () => {
  const listMembers = vi.fn();
  const listReservations = vi.fn();
  const listPendingMemberRequests = vi.fn();

  beforeEach(() => {
    listMembers.mockResolvedValue([{ id: 1 }]);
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
            listMembers,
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
    expect(text).toContain('Reservas administrativas');
    expect(text).toContain('Aprobaciones pendientes de miembros');
    expect(text).toContain('Administración de campeonatos');
    expect(text).toContain('Handoffs a monitoría');
  });
});
