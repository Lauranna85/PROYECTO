import { TestBed } from '@angular/core/testing';
import { vi } from 'vitest';

import { AuthStateService } from '../../../core/auth/auth-state.service';
import { ClassService } from '../../../core/classes/class.service';
import { ClassesPageComponent } from './classes-page.component';

describe('ClassesPageComponent', () => {
  const listClasses = vi.fn();
  const createClassSession = vi.fn();
  const enrollInClass = vi.fn();
  const loadPendingEnrollments = vi.fn();
  const confirmEnrollment = vi.fn();
  const rejectEnrollment = vi.fn();

  beforeEach(() => {
    listClasses.mockResolvedValue([
      {
        id: 10,
        classDate: '2026-06-26',
        timeSlot: 'MORNING',
        bowType: 'RECURVE',
        bowCategory: 'OLYMPIC',
        status: 'PUBLISHED',
        createdByMonitorId: 3,
        createdByMonitorName: 'Morgan Coach',
        notes: 'Intro class',
        requestedEnrollments: 1,
        confirmedEnrollments: 2,
        rejectedEnrollments: 0,
        currentUserEnrollmentId: null,
        currentUserEnrollmentStatus: null
      }
    ]);
    createClassSession.mockResolvedValue({});
    enrollInClass.mockResolvedValue({});
    loadPendingEnrollments.mockResolvedValue([]);
    confirmEnrollment.mockResolvedValue({});
    rejectEnrollment.mockResolvedValue({});
  });

  afterEach(() => {
    TestBed.resetTestingModule();
    vi.clearAllMocks();
  });

  it('shows publish and pending sections for monitor roles', async () => {
    await configureTestingModule(['ROLE_MONITOR']);

    const fixture = TestBed.createComponent(ClassesPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(loadPendingEnrollments).toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).toContain('Publicar clase');
    expect(fixture.nativeElement.textContent).toContain('Inscripciones pendientes');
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
  });

  it('renders classes returned by the backend', async () => {
    await configureTestingModule(['ROLE_STUDENT']);

    const fixture = TestBed.createComponent(ClassesPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(listClasses).toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).toContain('Morgan Coach');
    expect(fixture.nativeElement.textContent).toContain('Olímpico');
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
