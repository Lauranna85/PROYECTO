import { TestBed } from '@angular/core/testing';
import { vi } from 'vitest';

import { AuthStateService } from '../../../core/auth/auth-state.service';
import { ReservationService } from '../../../core/reservations/reservation.service';
import { ReservationsPageComponent } from './reservations-page.component';

function deferred<T>() {
  let resolve!: (value: T | PromiseLike<T>) => void;
  let reject!: (reason?: unknown) => void;
  const promise = new Promise<T>((res, rej) => {
    resolve = res;
    reject = rej;
  });

  return { promise, resolve, reject };
}

async function flushPromises(): Promise<void> {
  await Promise.resolve();
  await Promise.resolve();
}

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
        hasCapacity: true
      }
    ]);
    loadPendingReservations.mockResolvedValue([]);
    createReservation.mockResolvedValue(buildReservationResponse());
    approveReservation.mockResolvedValue(buildReservationResponse({ status: 'APPROVED' }));
    rejectReservation.mockResolvedValue(buildReservationResponse({ status: 'REJECTED' }));
    cancelReservation.mockResolvedValue(buildReservationResponse({ status: 'CANCELLED' }));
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
    expect(fixture.nativeElement.textContent).toContain('Hay plazas disponibles');
    expect(fixture.nativeElement.textContent).toContain('3 libres');
  });

  it('keeps the reservation form free of physical target selection', async () => {
    await configureTestingModule(['ROLE_STUDENT']);

    const fixture = TestBed.createComponent(ReservationsPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const form = fixture.nativeElement.querySelector('form');
    const selects = Array.from(form.querySelectorAll('select')) as HTMLSelectElement[];
    const notesTextarea = form.querySelector('textarea');

    expect(form.textContent).not.toContain('Diana');
    expect(selects).toHaveLength(1);
    expect(selects[0].getAttribute('formControlName')).toBe('timeSlot');
    expect(notesTextarea).toBeNull();
    expect(fixture.nativeElement.textContent).not.toContain('Notas opcionales');
  });

  it('opens a notes modal and submits the reservation from there', async () => {
    await configureTestingModule(['ROLE_STUDENT']);

    const fixture = TestBed.createComponent(ReservationsPageComponent);
    const component = fixture.componentInstance as any;
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const requestButton = fixture.nativeElement.querySelectorAll('.form-actions button')[1] as HTMLButtonElement;
    requestButton.click();
    fixture.detectChanges();

    expect(createReservation).not.toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).toContain('Notas opcionales');

    component.reservationRequestForm.controls.notes.setValue('  Llevo arco de préstamo.  ');
    fixture.detectChanges();

    const modalForm = fixture.nativeElement.querySelector('.reservation-request-form') as HTMLFormElement;
    modalForm.dispatchEvent(new Event('submit'));
    await fixture.whenStable();
    fixture.detectChanges();

    expect(createReservation).toHaveBeenCalledWith({
      reservationDate: component.form.controls.reservationDate.value,
      timeSlot: component.form.controls.timeSlot.value,
      notes: 'Llevo arco de préstamo.'
    });
    expect(fixture.nativeElement.textContent).toContain('La solicitud de reserva se envió correctamente y quedó pendiente de revisión.');
    expect(fixture.nativeElement.textContent).not.toContain('Notas opcionales');
  });

  it('blocks reservation submission when the current selection has no capacity', async () => {
    loadAvailability.mockResolvedValue([
      {
        reservationDate: '2026-06-26',
        timeSlot: 'MORNING',
        totalTargets: 4,
        reservedCount: 4,
        availableCount: 0,
        hasCapacity: false
      }
    ]);
    await configureTestingModule(['ROLE_STUDENT']);

    const fixture = TestBed.createComponent(ReservationsPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const submitButton = fixture.nativeElement.querySelectorAll('.form-actions button')[1] as HTMLButtonElement;
    submitButton.click();
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Turno completo');
    expect(submitButton.disabled).toBe(true);
    expect(createReservation).not.toHaveBeenCalled();
  });

  it('clears stale availability when the user changes the selected slot', async () => {
    await configureTestingModule(['ROLE_STUDENT']);

    const fixture = TestBed.createComponent(ReservationsPageComponent);
    const component = fixture.componentInstance as any;
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    component.form.controls.timeSlot.setValue('AFTERNOON');
    fixture.detectChanges();

    const submitButton = fixture.nativeElement.querySelectorAll('.form-actions button')[1] as HTMLButtonElement;

    expect(fixture.nativeElement.textContent).not.toContain('3 libres');
    expect(fixture.nativeElement.textContent).toContain('Consulta la disponibilidad para la fecha y franja seleccionadas.');
    expect(submitButton.disabled).toBe(true);
  });

  it('ignores a late outdated availability response after the user requests a newer selection', async () => {
    const requestA = deferred<
      {
        reservationDate: string;
        timeSlot: 'MORNING' | 'AFTERNOON';
        totalTargets: number;
        reservedCount: number;
        availableCount: number;
        hasCapacity: boolean;
      }[]
    >();
    const requestB = deferred<
      {
        reservationDate: string;
        timeSlot: 'MORNING' | 'AFTERNOON';
        totalTargets: number;
        reservedCount: number;
        availableCount: number;
        hasCapacity: boolean;
      }[]
    >();
    loadAvailability.mockImplementation((_date: string, timeSlot: 'MORNING' | 'AFTERNOON') => {
      if (timeSlot === 'MORNING') {
        return requestA.promise;
      }

      return requestB.promise;
    });
    await configureTestingModule(['ROLE_STUDENT']);

    const fixture = TestBed.createComponent(ReservationsPageComponent);
    const component = fixture.componentInstance as any;
    fixture.detectChanges();

    component.form.controls.timeSlot.setValue('AFTERNOON');
    fixture.detectChanges();

    const latestRequest = component.loadAvailability();
    fixture.detectChanges();

    requestB.resolve([
      {
        reservationDate: component.form.controls.reservationDate.value,
        timeSlot: 'AFTERNOON',
        totalTargets: 4,
        reservedCount: 3,
        availableCount: 1,
        hasCapacity: true
      }
    ]);
    await latestRequest;
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('1 libres');
    expect(fixture.nativeElement.textContent).toContain('Hay plazas disponibles');

    requestA.resolve([
      {
        reservationDate: component.form.controls.reservationDate.value,
        timeSlot: 'MORNING',
        totalTargets: 4,
        reservedCount: 1,
        availableCount: 3,
        hasCapacity: true
      }
    ]);
    await requestA.promise;
    await flushPromises();
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('1 libres');
    expect(fixture.nativeElement.textContent).not.toContain('3 libres');
    expect(fixture.nativeElement.textContent).not.toContain('Consulta la disponibilidad para la fecha y franja seleccionadas.');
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

  function buildReservationResponse(overrides: Partial<Record<string, unknown>> = {}) {
    return {
      reservationId: 42,
      memberId: 7,
      targetId: 3,
      targetCode: 'D-03',
      reservationDate: '2026-06-26',
      timeSlot: 'MORNING',
      status: 'PENDING',
      requestType: 'STANDARD',
      approvedByMonitorId: null,
      approvedAt: null,
      notes: null,
      createdAt: '2026-06-20T10:00:00Z',
      updatedAt: '2026-06-20T10:00:00Z',
      ...overrides
    };
  }
});
