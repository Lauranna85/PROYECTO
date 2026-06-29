import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { authTokenInterceptor } from '../auth/auth.interceptor';
import { AuthStateService } from '../auth/auth-state.service';
import { AuthStorageService } from '../auth/auth-storage.service';
import { APP_ENVIRONMENT } from '../config/app-environment.token';
import { ClassService } from './class.service';

describe('ClassService', () => {
  let classService: ClassService;
  let authState: AuthStateService;
  let httpTestingController: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();

    TestBed.configureTestingModule({
      providers: [
        AuthStorageService,
        AuthStateService,
        ClassService,
        provideHttpClient(withInterceptors([authTokenInterceptor])),
        provideHttpClientTesting(),
        {
          provide: APP_ENVIRONMENT,
          useValue: {
            production: false,
            apiBaseUrl: 'http://localhost:8080/api/v1'
          }
        }
      ]
    });

    classService = TestBed.inject(ClassService);
    authState = TestBed.inject(AuthStateService);
    httpTestingController = TestBed.inject(HttpTestingController);

    authState.setTokens({
      accessToken: 'access-token',
      refreshToken: 'refresh-token',
      tokenType: 'Bearer',
      expiresIn: 900,
      accountStatus: 'ACTIVE'
    });
  });

  afterEach(() => {
    try {
      httpTestingController.verify();
    } finally {
      localStorage.clear();
      TestBed.resetTestingModule();
    }
  });

  it('lists classes for authenticated users', async () => {
    const promise = classService.listClasses();

    const request = httpTestingController.expectOne('http://localhost:8080/api/v1/classes');
    expect(request.request.method).toBe('GET');
    expect(request.request.headers.get('Authorization')).toBe('Bearer access-token');
    request.flush([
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
        cancellationReason: null,
        cancelledAt: null,
        requestedEnrollments: 1,
        confirmedEnrollments: 2,
        rejectedEnrollments: 0,
        currentUserEnrollmentId: null,
        currentUserEnrollmentStatus: null,
        studentEnrollments: [
          {
            enrollmentId: 22,
            studentMemberId: 7,
            studentName: 'Alex Member',
            status: 'CONFIRMED'
          }
        ]
      }
    ]);

    await expect(promise).resolves.toHaveLength(1);
  });

  it('creates class sessions for privileged users', async () => {
    const promise = classService.createClassSession({
      classDate: '2026-06-28',
      timeSlot: 'AFTERNOON',
      bowType: 'COMPOUND',
      bowCategory: 'COMPOUND',
      notes: 'Advanced tuning'
    });

    const request = httpTestingController.expectOne('http://localhost:8080/api/v1/classes');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({
      classDate: '2026-06-28',
      timeSlot: 'AFTERNOON',
      bowType: 'COMPOUND',
      bowCategory: 'COMPOUND',
      notes: 'Advanced tuning'
    });
    request.flush({ id: 99, status: 'PUBLISHED' });

    await expect(promise).resolves.toMatchObject({ id: 99, status: 'PUBLISHED' });
  });

  it('posts class cancellations with a required reason', async () => {
    const promise = classService.cancelClassSession(11, { reason: 'Lluvia intensa' });

    const request = httpTestingController.expectOne('http://localhost:8080/api/v1/classes/11/cancel');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ reason: 'Lluvia intensa' });
    request.flush({ id: 11, status: 'CANCELLED', cancellationReason: 'Lluvia intensa' });

    await expect(promise).resolves.toMatchObject({ id: 11, status: 'CANCELLED', cancellationReason: 'Lluvia intensa' });
  });

  it('posts enrollment and review actions to the backend', async () => {
    const enrollPromise = classService.enrollInClass(11);
    const enrollRequest = httpTestingController.expectOne('http://localhost:8080/api/v1/classes/11/enrollments');
    expect(enrollRequest.request.method).toBe('POST');
    expect(enrollRequest.request.body).toEqual({});
    enrollRequest.flush({ enrollmentId: 21, status: 'REQUESTED' });
    await expect(enrollPromise).resolves.toMatchObject({ enrollmentId: 21, status: 'REQUESTED' });

    const confirmPromise = classService.confirmEnrollment(11, 21);
    const confirmRequest = httpTestingController.expectOne('http://localhost:8080/api/v1/classes/11/enrollments/21/confirm');
    expect(confirmRequest.request.method).toBe('POST');
    expect(confirmRequest.request.body).toEqual({});
    confirmRequest.flush({ enrollmentId: 21, status: 'CONFIRMED' });
    await expect(confirmPromise).resolves.toMatchObject({ status: 'CONFIRMED' });

    const rejectPromise = classService.rejectEnrollment(11, 22);
    const rejectRequest = httpTestingController.expectOne('http://localhost:8080/api/v1/classes/11/enrollments/22/reject');
    expect(rejectRequest.request.method).toBe('POST');
    expect(rejectRequest.request.body).toEqual({});
    rejectRequest.flush({ enrollmentId: 22, status: 'REJECTED' });
    await expect(rejectPromise).resolves.toMatchObject({ status: 'REJECTED' });
  });

  it('loads pending enrollments for monitors and admins', async () => {
    const promise = classService.loadPendingEnrollments();

    const request = httpTestingController.expectOne('http://localhost:8080/api/v1/classes/pending-enrollments');
    expect(request.request.method).toBe('GET');
    request.flush([
      {
        enrollmentId: 44,
        classSessionId: 12,
        classDate: '2026-06-29',
        timeSlot: 'MORNING',
        bowType: 'RECURVE',
        bowCategory: 'OLYMPIC',
        studentMemberId: 7,
        studentName: 'Alex Member',
        status: 'REQUESTED',
        requestedAt: '2026-06-20T10:00:00',
        notes: 'Need basics'
      }
    ]);

    await expect(promise).resolves.toHaveLength(1);
  });
});
