import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { vi } from 'vitest';

import { AdminService } from '../../../core/admin/admin.service';
import { toIsoDate } from '../../../shared/utils/page-helpers';
import { AdminReservationsPageComponent } from './admin-reservations-page.component';

describe('AdminReservationsPageComponent', () => {
  const listReservations = vi.fn();
  const today = toIsoDate(new Date());
  const tomorrowDate = new Date();
  tomorrowDate.setDate(tomorrowDate.getDate() + 1);
  const tomorrow = toIsoDate(tomorrowDate);

  beforeEach(() => {
    listReservations.mockResolvedValue([
      {
        reservationId: 44,
        memberId: 7,
        memberFullName: 'Alice Archer',
        targetId: 1,
        targetCode: 'TARGET-1',
        reservationDate: today,
        timeSlot: 'MORNING',
        status: 'APPROVED',
        requestType: 'STUDENT_REQUEST',
        approvedByMonitorId: 1,
        approvedAt: `${today}T12:00:00`,
        notes: 'Needs lane practice',
        createdAt: `${today}T10:00:00`,
        updatedAt: `${today}T12:00:00`
      },
      {
        reservationId: 45,
        memberId: 8,
        memberFullName: 'Bruno Bow',
        targetId: 2,
        targetCode: 'TARGET-2',
        reservationDate: tomorrow,
        timeSlot: 'AFTERNOON',
        status: 'PENDING',
        requestType: 'MONITOR_DIRECT',
        approvedByMonitorId: null,
        approvedAt: null,
        notes: null,
        createdAt: `${tomorrow}T09:00:00`,
        updatedAt: `${tomorrow}T09:00:00`
      },
      {
        reservationId: 46,
        memberId: 9,
        memberFullName: 'Carla Cancel',
        targetId: 3,
        targetCode: 'TARGET-3',
        reservationDate: tomorrow,
        timeSlot: 'MORNING',
        status: 'CANCELLED',
        requestType: 'ADMIN_DIRECT',
        approvedByMonitorId: null,
        approvedAt: null,
        notes: 'Cancelled by admin',
        createdAt: `${tomorrow}T08:00:00`,
        updatedAt: `${tomorrow}T08:30:00`
      }
    ]);
  });

  afterEach(() => {
    TestBed.resetTestingModule();
    vi.clearAllMocks();
  });

  it('renders the administrative reservation day view with clear supervision messaging', async () => {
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
    expect(fixture.nativeElement.textContent).toContain('Reservas administrativas por fecha');
    expect(fixture.nativeElement.textContent).toContain('Fecha de consulta');
    expect(fixture.nativeElement.textContent).toContain('No aprueba, rechaza ni cancela directamente');
    expect(fixture.nativeElement.textContent).toContain('Alice Archer');
    expect(fixture.nativeElement.textContent).toContain('TARGET-1');
  });

  it('filters reservations by the selected day and keeps cancelled items visible', async () => {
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

    const dateInput = fixture.nativeElement.querySelector('input[type="date"]') as HTMLInputElement;
    dateInput.value = tomorrow;
    dateInput.dispatchEvent(new Event('input'));
    fixture.detectChanges();

    const text = fixture.nativeElement.textContent;

    expect(text).toContain('Bruno Bow');
    expect(text).toContain('Carla Cancel');
    expect(text).toContain('Cancelado');
    expect(text).not.toContain('Alice Archer');
  });
});
