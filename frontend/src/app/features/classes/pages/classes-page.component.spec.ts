import { TestBed } from '@angular/core/testing';
import { vi } from 'vitest';

import { AuthStateService } from '../../../core/auth/auth-state.service';
import { ClassService } from '../../../core/classes/class.service';
import { ClassesPageComponent } from './classes-page.component';

describe('ClassesPageComponent', () => {
  const listClasses = vi.fn();
  const createClassSession = vi.fn();
  const cancelClassSession = vi.fn();
  const enrollInClass = vi.fn();
  const loadPendingEnrollments = vi.fn();
  const confirmEnrollment = vi.fn();
  const rejectEnrollment = vi.fn();

  function isoDatePlusDays(days: number): string {
    const date = new Date();
    date.setDate(date.getDate() + days);
    const offsetDate = new Date(date.getTime() - date.getTimezoneOffset() * 60_000);
    return offsetDate.toISOString().slice(0, 10);
  }

  function allClassesFixture() {
    const today = isoDatePlusDays(0);
    const tomorrow = isoDatePlusDays(1);

    return [
      {
        id: 10,
        classDate: today,
        timeSlot: 'MORNING',
        bowType: 'RECURVE',
        bowCategory: 'OLYMPIC',
        status: 'PUBLISHED',
        createdByMonitorId: 3,
        createdByMonitorName: 'Morgan Coach',
        notes: 'Intro class',
        cancellationReason: null,
        cancelledAt: null,
        requestedEnrollments: 1,
        confirmedEnrollments: 2,
        rejectedEnrollments: 0,
        currentUserEnrollmentId: null,
        currentUserEnrollmentStatus: null,
        studentEnrollments: [
          { enrollmentId: 100, studentMemberId: 20, studentName: 'Carla Confirmada', status: 'CONFIRMED' },
          { enrollmentId: 101, studentMemberId: 21, studentName: 'Pablo Pendiente', status: 'REQUESTED' }
        ]
      },
      {
        id: 11,
        classDate: today,
        timeSlot: 'AFTERNOON',
        bowType: 'RECURVE',
        bowCategory: 'OLYMPIC',
        status: 'PUBLISHED',
        createdByMonitorId: 7,
        createdByMonitorName: 'Alex Member',
        notes: 'Monitor session',
        cancellationReason: null,
        cancelledAt: null,
        requestedEnrollments: 1,
        confirmedEnrollments: 3,
        rejectedEnrollments: 0,
        currentUserEnrollmentId: null,
        currentUserEnrollmentStatus: null,
        studentEnrollments: [
          { enrollmentId: 102, studentMemberId: 22, studentName: 'Lucía Alumna', status: 'CONFIRMED' },
          { enrollmentId: 104, studentMemberId: 23, studentName: 'Paula Pendiente', status: 'REQUESTED' }
        ]
      },
      {
        id: 12,
        classDate: tomorrow,
        timeSlot: 'MORNING',
        bowType: 'TRADITIONAL',
        bowCategory: 'BAREBOW',
        status: 'CANCELLED',
        createdByMonitorId: 7,
        createdByMonitorName: 'Alex Member',
        notes: 'Next day session',
        cancellationReason: 'Tormenta',
        cancelledAt: `${tomorrow}T08:30:00`,
        requestedEnrollments: 0,
        confirmedEnrollments: 1,
        rejectedEnrollments: 0,
        currentUserEnrollmentId: 51,
        currentUserEnrollmentStatus: 'CONFIRMED',
        studentEnrollments: [{ enrollmentId: 103, studentMemberId: 7, studentName: 'Alex Member', status: 'CONFIRMED' }]
      }
    ];
  }

  function monitorScopedClassesFixture() {
    return allClassesFixture().filter((classSession) => classSession.createdByMonitorId === 7);
  }

  beforeEach(() => {
    listClasses.mockResolvedValue(allClassesFixture());
    createClassSession.mockResolvedValue({});
    cancelClassSession.mockResolvedValue({ id: 11, status: 'CANCELLED', cancellationReason: 'Motivo' });
    enrollInClass.mockResolvedValue({});
    loadPendingEnrollments.mockResolvedValue([]);
    confirmEnrollment.mockResolvedValue({});
    rejectEnrollment.mockResolvedValue({});
  });

  afterEach(() => {
    TestBed.resetTestingModule();
    vi.clearAllMocks();
  });

  it('shows the schedule and pending sections for monitor roles', async () => {
    listClasses.mockResolvedValue(monitorScopedClassesFixture());
    await configureTestingModule(['ROLE_MONITOR']);

    const fixture = TestBed.createComponent(ClassesPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(loadPendingEnrollments).toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).toContain('Agenda de clases');
    expect(fixture.nativeElement.textContent).toContain('Inscripciones pendientes');
    expect((fixture.nativeElement.querySelector('input[type="date"]') as HTMLInputElement).value).toBe(
      fixture.componentInstance['today']
    );
  });

  it('shows the student enrollment action for student roles', async () => {
    await configureTestingModule(['ROLE_STUDENT']);

    const fixture = TestBed.createComponent(ClassesPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(loadPendingEnrollments).not.toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).toContain('Inscribirme a la clase');
    expect(fixture.nativeElement.textContent).toContain('Mi inscripción');
    expect(fixture.nativeElement.textContent).not.toContain('Alumnado de la clase');
  });

  it('filters student classes by the selected date', async () => {
    await configureTestingModule(['ROLE_STUDENT']);

    const fixture = TestBed.createComponent(ClassesPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.componentInstance['updateSelectedScheduleDate'](isoDatePlusDays(0));
    fixture.detectChanges();

    expect(listClasses).toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).toContain('Morgan Coach');
    expect(fixture.nativeElement.textContent).toContain('Olímpico');
    expect(fixture.nativeElement.textContent).not.toContain('Next day session');
  });

  it('shows monitor classes based on the backend-scoped response', async () => {
    listClasses.mockResolvedValue(monitorScopedClassesFixture());
    await configureTestingModule(['ROLE_MONITOR']);

    const fixture = TestBed.createComponent(ClassesPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.componentInstance['updateSelectedScheduleDate'](isoDatePlusDays(0));
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Tienes 1 clase en esta fecha.');
    expect(fixture.nativeElement.textContent).toContain('Alex Member');
    expect(fixture.nativeElement.textContent).toContain('Monitor session');
    expect(fixture.nativeElement.textContent).toContain('Lucía Alumna');
    expect(fixture.nativeElement.textContent).not.toContain('Next day session');
  });

  it('shows monitor rosters grouped by confirmed and pending students', async () => {
    listClasses.mockResolvedValue(monitorScopedClassesFixture());
    await configureTestingModule(['ROLE_MONITOR']);

    const fixture = TestBed.createComponent(ClassesPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.componentInstance['updateSelectedScheduleDate'](isoDatePlusDays(0));
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Alumnado de la clase');
    expect(fixture.nativeElement.textContent).toContain('Confirmadas');
    expect(fixture.nativeElement.textContent).toContain('Pendientes de confirmar');
    expect(fixture.nativeElement.textContent).toContain('Lucía Alumna');
    expect(fixture.nativeElement.textContent).toContain('Paula Pendiente');
    expect(fixture.nativeElement.textContent).not.toContain('Carla Confirmada');
  });

  it('shows confirmed students their cancelled classes with the cancellation reason', async () => {
    await configureTestingModule(['ROLE_STUDENT']);

    const fixture = TestBed.createComponent(ClassesPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.componentInstance['updateSelectedScheduleDate'](isoDatePlusDays(1));
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Clase cancelada');
    expect(fixture.nativeElement.textContent).toContain('Tormenta');
    expect(fixture.nativeElement.textContent).toContain('Tu plaza estaba confirmada antes de la cancelación.');
  });

  it('lets monitors open the cancellation form for their published class', async () => {
    listClasses.mockResolvedValue(monitorScopedClassesFixture());
    await configureTestingModule(['ROLE_MONITOR']);

    const fixture = TestBed.createComponent(ClassesPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const button = Array.from(fixture.nativeElement.querySelectorAll('button')).find((element) =>
      (element as HTMLButtonElement).textContent?.includes('Cancelar clase')
    ) as HTMLButtonElement;

    button.click();
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Motivo de cancelación');
    expect(fixture.nativeElement.textContent).toContain('La cancelación se reflejará al momento en la web para las plazas confirmadas.');
  });

  async function configureTestingModule(roles: string[]): Promise<void> {
    await TestBed.configureTestingModule({
      imports: [ClassesPageComponent],
      providers: [
        {
          provide: ClassService,
          useValue: {
            listClasses,
            createClassSession,
            cancelClassSession,
            enrollInClass,
            loadPendingEnrollments,
            confirmEnrollment,
            rejectEnrollment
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
              bowType: 'RECURVE',
              bowCategory: 'OLYMPIC',
              competitionCategory: null,
              roles
            })
          }
        }
      ]
    }).compileComponents();
  }
});
