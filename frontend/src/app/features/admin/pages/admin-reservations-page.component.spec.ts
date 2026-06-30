import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { vi } from 'vitest';

import { AdminService } from '../../../core/admin/admin.service';
import { AdminReservationsPageComponent } from './admin-reservations-page.component';

describe('AdminReservationsPageComponent', () => {
  const listReservations = vi.fn();

  beforeEach(() => {
    listReservations.mockResolvedValue([
      {
        reservationId: 44,
        memberId: 7,
        memberFullName: 'Alice Archer',
        targetId: 1,
        targetCode: 'TARGET-1',
        reservationDate: '2026-07-01',
        timeSlot: 'MORNING',
        status: 'APPROVED',
        requestType: 'STUDENT_REQUEST',
        approvedByMonitorId: 1,
        approvedAt: '2026-06-30T12:00:00',
        notes: 'Needs lane practice',
        createdAt: '2026-06-30T10:00:00',
        updatedAt: '2026-06-30T12:00:00'
      }
    ]);
  });

  afterEach(() => {
    TestBed.resetTestingModule();
    vi.clearAllMocks();
  });

  it('renders the administrative reservation overview with clear supervision messaging', async () => {
    await TestBed.configureTestingModule({
      imports: [AdminReservationsPageComponent],
      providers: [
        provideRouter([]),
        {
          provide: AdminService,
          useValue: { listReservations }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AdminReservationsPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(listReservations).toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).toContain('Panorama administrativo de reservas');
    expect(fixture.nativeElement.textContent).toContain('No aprueba, rechaza ni cancela directamente');
    expect(fixture.nativeElement.textContent).toContain('Alice Archer');
    expect(fixture.nativeElement.textContent).toContain('TARGET-1');
  });
});
