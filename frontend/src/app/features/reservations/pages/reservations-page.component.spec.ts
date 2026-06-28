import { TestBed } from '@angular/core/testing';
import { vi } from 'vitest';

import { AuthStateService } from '../../../core/auth/auth-state.service';
import { ReservationService } from '../../../core/reservations/reservation.service';
import { ReservationsPageComponent } from './reservations-page.component';

describe('ReservationsPageComponent', () => {
  const loadAvailability = vi.fn();
  const loadPendingReservations = vi.fn();
  const createReservation = vi.fn();
  const approveReservation = vi.fn();
  const rejectReservation = vi.fn();
  const cancelReservation = vi.fn();

  beforeEach(() => {
    loadAvailability.mockResolvedValue([
      {
        reservationDate: '2026-06-26',
        timeSlot: 'MORNING',
        totalTargets: 4,
        reservedCount: 1,
        availableCount: 3,
        targets: [
          {
            targetId: 1,
            targetCode: 'T-01',
            targetName: 'Target 1',
            available: true,
            reservationId: null,
            reservationStatus: null
          }
        ]
      }
    ]);
    loadPendingReservations.mockResolvedValue([]);
    createReservation.mockResolvedValue({});
    approveReservation.mockResolvedValue({});
    rejectReservation.mockResolvedValue({});
    cancelReservation.mockResolvedValue({});
  });

  afterEach(() => {
    TestBed.resetTestingModule();
    vi.clearAllMocks();
  });

  it('shows the reviewer area for monitor roles', async () => {
    await configureTestingModule(['ROLE_MONITOR']);

    const fixture = TestBed.createComponent(ReservationsPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(loadPendingReservations).toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).toContain('Revisión pendiente');
  });

  it('hides the reviewer area for student roles', async () => {
    await configureTestingModule(['ROLE_STUDENT']);

    const fixture = TestBed.createComponent(ReservationsPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(loadPendingReservations).not.toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).not.toContain('Revisión pendiente');
  });

  it('renders availability returned by the backend', async () => {
    await configureTestingModule(['ROLE_STUDENT']);

    const fixture = TestBed.createComponent(ReservationsPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(loadAvailability).toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).toContain('Target 1');
    expect(fixture.nativeElement.textContent).toContain('3 disponibles');
  });

  async function configureTestingModule(roles: string[]): Promise<void> {
    await TestBed.configureTestingModule({
      imports: [ReservationsPageComponent],
      providers: [
        {
          provide: ReservationService,
          useValue: {
            loadAvailability,
            loadPendingReservations,
            createReservation,
            approveReservation,
            rejectReservation,
            cancelReservation
          }
        },
        {
          provide: AuthStateService,
          useValue: {
            member: () => ({
              id: 7,
              firstName: 'Alex',
              lastName: 'Member',
              email: 'member@example.com',
              phone: '555-0100',
              birthDate: null,
              dni: '12345678A',
              licenseNumber: null,
              licenseExpiryDate: null,
              accountStatus: 'ACTIVE',
              memberType: 'STUDENT',
              bowType: null,
              bowCategory: null,
              competitionCategory: null,
              roles
            })
          }
        }
      ]
    }).compileComponents();
  }
});
