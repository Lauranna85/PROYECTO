import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { authTokenInterceptor } from '../auth/auth.interceptor';
import { AuthStateService } from '../auth/auth-state.service';
import { AuthStorageService } from '../auth/auth-storage.service';
import { APP_ENVIRONMENT } from '../config/app-environment.token';
import { ReservationService } from './reservation.service';

describe('ReservationService', () => {
  let reservationService: ReservationService;
  let authState: AuthStateService;
  let httpTestingController: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();

    TestBed.configureTestingModule({
      providers: [
        AuthStorageService,
        AuthStateService,
        ReservationService,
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

    reservationService = TestBed.inject(ReservationService);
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

  it('loads availability for the selected date and slot', async () => {
    const availabilityPromise = reservationService.loadAvailability('2026-06-26', 'MORNING');

    const request = httpTestingController.expectOne(
      'http://localhost:8080/api/v1/reservations/availability?date=2026-06-26&timeSlot=MORNING'
    );
    expect(request.request.method).toBe('GET');
    expect(request.request.headers.get('Authorization')).toBe('Bearer access-token');
    request.flush([
      {
        reservationDate: '2026-06-26',
        timeSlot: 'MORNING',
        totalTargets: 4,
        reservedCount: 1,
        availableCount: 3,
        targets: []
      }
    ]);

    await expect(availabilityPromise).resolves.toEqual([
      {
        reservationDate: '2026-06-26',
        timeSlot: 'MORNING',
        totalTargets: 4,
        reservedCount: 1,
        availableCount: 3,
        targets: []
      }
    ]);
  });

  it('creates a reservation request', async () => {
    const createPromise = reservationService.createReservation({
      targetId: 2,
      reservationDate: '2026-06-26',
      timeSlot: 'AFTERNOON',
      notes: 'Need tuning practice'
    });

    const request = httpTestingController.expectOne('http://localhost:8080/api/v1/reservations');
    expect(request.request.method).toBe('POST');
    expect(request.request.headers.get('Authorization')).toBe('Bearer access-token');
    expect(request.request.body).toEqual({
      targetId: 2,
      reservationDate: '2026-06-26',
      timeSlot: 'AFTERNOON',
      notes: 'Need tuning practice'
    });
    request.flush({
      reservationId: 55,
      memberId: 7,
      targetId: 2,
      targetCode: 'T-02',
      reservationDate: '2026-06-26',
      timeSlot: 'AFTERNOON',
      status: 'PENDING',
      requestType: 'STUDENT_REQUEST',
      approvedByMonitorId: null,
      approvedAt: null,
      notes: 'Need tuning practice',
      createdAt: '2026-06-20T10:00:00',
      updatedAt: '2026-06-20T10:00:00'
    });

    await expect(createPromise).resolves.toMatchObject({
      reservationId: 55,
      status: 'PENDING',
      targetCode: 'T-02'
    });
  });

  it('loads pending reservations for reviewers', async () => {
    const pendingPromise = reservationService.loadPendingReservations();

    const request = httpTestingController.expectOne('http://localhost:8080/api/v1/reservations/pending');
    expect(request.request.method).toBe('GET');
    expect(request.request.headers.get('Authorization')).toBe('Bearer access-token');
    request.flush([
      {
        reservationId: 77,
        memberId: 12,
        targetId: 1,
        targetCode: 'T-01',
        reservationDate: '2026-06-26',
        timeSlot: 'MORNING',
        requestType: 'STUDENT_REQUEST',
        notes: 'Need practice',
        createdAt: '2026-06-20T11:00:00'
      }
    ]);

    await expect(pendingPromise).resolves.toHaveLength(1);
  });

  it('posts reviewer actions and cancellation to the backend', async () => {
    const approvePromise = reservationService.approveReservation(77);
    const approveRequest = httpTestingController.expectOne('http://localhost:8080/api/v1/reservations/77/approve');
    expect(approveRequest.request.method).toBe('POST');
    expect(approveRequest.request.body).toEqual({});
    approveRequest.flush({ reservationId: 77, status: 'APPROVED' });
    await expect(approvePromise).resolves.toMatchObject({ status: 'APPROVED' });

    const rejectPromise = reservationService.rejectReservation(78);
    const rejectRequest = httpTestingController.expectOne('http://localhost:8080/api/v1/reservations/78/reject');
    expect(rejectRequest.request.method).toBe('POST');
    expect(rejectRequest.request.body).toEqual({});
    rejectRequest.flush({ reservationId: 78, status: 'REJECTED' });
    await expect(rejectPromise).resolves.toMatchObject({ status: 'REJECTED' });

    const cancelPromise = reservationService.cancelReservation(79);
    const cancelRequest = httpTestingController.expectOne('http://localhost:8080/api/v1/reservations/79/cancel');
    expect(cancelRequest.request.method).toBe('POST');
    expect(cancelRequest.request.body).toEqual({});
    cancelRequest.flush({ reservationId: 79, status: 'CANCELLED' });
    await expect(cancelPromise).resolves.toMatchObject({ status: 'CANCELLED' });
  });
});
