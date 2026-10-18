import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { authTokenInterceptor } from '../auth/auth.interceptor';
import { AuthStateService } from '../auth/auth-state.service';
import { AuthStorageService } from '../auth/auth-storage.service';
import { APP_ENVIRONMENT } from '../config/app-environment.token';
import { AdminService } from './admin.service';

describe('AdminService', () => {
  let adminService: AdminService;
  let authState: AuthStateService;
  let httpTestingController: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();

    TestBed.configureTestingModule({
      providers: [
        AuthStorageService,
        AuthStateService,
        AdminService,
        provideHttpClient(withInterceptors([authTokenInterceptor])),
        provideHttpClientTesting(),
        {
          provide: APP_ENVIRONMENT,
          useValue: {
            production: false,
            apiBaseUrl: '/api/v1'
          }
        }
      ]
    });

    adminService = TestBed.inject(AdminService);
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

  it('loads pending member requests from the admin endpoint', async () => {
    const promise = adminService.listPendingMemberRequests();

    const request = httpTestingController.expectOne('/api/v1/admin/member-requests/pending');
    expect(request.request.method).toBe('GET');
    expect(request.request.headers.get('Authorization')).toBe('Bearer access-token');
    request.flush([
      {
        id: 21,
        firstName: 'Jordan',
        lastName: 'Applicant',
        email: 'jordan@example.com',
        phone: '555-0199',
        dni: '12345678A',
        birthDate: '2000-01-15',
        licenseNumber: null,
        licenseExpiryDate: null,
        memberType: 'STUDENT',
        accountStatus: 'PENDING_APPROVAL',
        roles: ['ROLE_STUDENT'],
        createdAt: '2026-06-25T12:00:00'
      }
    ]);

    await expect(promise).resolves.toHaveLength(1);
  });

  it('loads member summary, member search and reservation administrative overviews', async () => {
    const summaryPromise = adminService.getMemberDirectorySummary();

    const summaryRequest = httpTestingController.expectOne('/api/v1/admin/members/summary');
    expect(summaryRequest.request.method).toBe('GET');
    summaryRequest.flush({ totalMembers: 14, activeMembers: 11, disabledMembers: 2 });

    await expect(summaryPromise).resolves.toMatchObject({ totalMembers: 14, activeMembers: 11, disabledMembers: 2 });

    const membersPromise = adminService.listMembers('Alice Archer', 1);

    const membersRequest = httpTestingController.expectOne(
      (request) => request.url === '/api/v1/members'
        && request.params.get('q') === 'Alice Archer'
        && request.params.get('page') === '1'
    );
    expect(membersRequest.request.method).toBe('GET');
    membersRequest.flush({
      items: [{
        id: 7,
        firstName: 'Alice',
        lastName: 'Archer',
        email: 'alice@example.com',
        phone: null,
        birthDate: null,
        dni: '12345678A',
        licenseNumber: null,
        licenseExpiryDate: null,
        accountStatus: 'ACTIVE',
        memberType: 'STUDENT',
        bowType: null,
        bowCategory: null,
        competitionCategory: null,
        roles: ['ROLE_STUDENT']
      }],
      hasMore: true
    });

    await expect(membersPromise).resolves.toMatchObject({ hasMore: true, items: [{ id: 7 }] });

    const updatePromise = adminService.updateMember(7, {
      firstName: 'Alicia',
      lastName: 'Archer',
      email: 'alice@example.com',
      phone: '555-0101',
      dni: '12345678A',
      birthDate: '2000-01-01',
      licenseNumber: 'LIC-7',
      licenseExpiryDate: '2030-06-01',
      memberType: 'STUDENT',
      accountStatus: 'ACTIVE',
      bowType: null,
      bowCategory: null,
      competitionCategory: null
    });

    const updateRequest = httpTestingController.expectOne('/api/v1/admin/members/7');
    expect(updateRequest.request.method).toBe('PUT');
    updateRequest.flush({
      id: 7,
      firstName: 'Alicia',
      lastName: 'Archer',
      email: 'alice@example.com',
      phone: '555-0101',
      birthDate: '2000-01-01',
      dni: '12345678A',
      licenseNumber: 'LIC-7',
      licenseExpiryDate: '2030-06-01',
      accountStatus: 'ACTIVE',
      memberType: 'STUDENT',
      bowType: null,
      bowCategory: null,
      competitionCategory: null,
      roles: ['ROLE_STUDENT']
    });

    await expect(updatePromise).resolves.toMatchObject({ firstName: 'Alicia' });

    const disablePromise = adminService.disableMember(7);

    const disableRequest = httpTestingController.expectOne('/api/v1/admin/members/7');
    expect(disableRequest.request.method).toBe('DELETE');
    disableRequest.flush({ memberId: 7, accountStatus: 'DISABLED', message: 'Removed.' });

    await expect(disablePromise).resolves.toMatchObject({ accountStatus: 'DISABLED' });

    const reservationsPromise = adminService.listReservations();

    const reservationsRequest = httpTestingController.expectOne('/api/v1/admin/reservations');
    expect(reservationsRequest.request.method).toBe('GET');
    reservationsRequest.flush([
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
        approvedByMonitorId: 2,
        approvedAt: '2026-06-30T12:00:00',
        notes: 'Needs lane practice',
        createdAt: '2026-06-30T10:00:00',
        updatedAt: '2026-06-30T12:00:00'
      }
    ]);

    await expect(reservationsPromise).resolves.toHaveLength(1);

    const trainingPromise = adminService.listTrainingClasses('2026-07-15');

    const trainingRequest = httpTestingController.expectOne('/api/v1/admin/classes?date=2026-07-15');
    expect(trainingRequest.request.method).toBe('GET');
    trainingRequest.flush([
      {
        id: 41,
        classDate: '2026-07-15',
        timeSlot: 'MORNING',
        bowType: 'RECURVE',
        bowCategory: 'OLYMPIC',
        status: 'PUBLISHED',
        createdByMonitorId: 7,
        createdByMonitorName: 'Monitor Uno',
        notes: 'Trabajo técnico',
        cancellationReason: null,
        cancelledAt: null,
        requestedEnrollments: 1,
        confirmedEnrollments: 2,
        rejectedEnrollments: 0,
        createdAt: '2026-07-10T09:00:00',
        updatedAt: '2026-07-10T09:00:00'
      }
    ]);

    await expect(trainingPromise).resolves.toHaveLength(1);

    const deleteTrainingPromise = adminService.deleteTrainingClass(41);

    const deleteTrainingRequest = httpTestingController.expectOne('/api/v1/admin/classes/41');
    expect(deleteTrainingRequest.request.method).toBe('DELETE');
    deleteTrainingRequest.flush({
      classSessionId: 41,
      deletedEnrollments: 3,
      message: 'La clase y sus inscripciones asociadas se eliminaron definitivamente.'
    });

    await expect(deleteTrainingPromise).resolves.toMatchObject({ classSessionId: 41, deletedEnrollments: 3 });
  });

  it('posts approval and rejection actions to the backend', async () => {
    const approvePromise = adminService.approveMemberRequest(21);
    const approveRequest = httpTestingController.expectOne('/api/v1/admin/member-requests/21/approve');
    expect(approveRequest.request.method).toBe('POST');
    expect(approveRequest.request.body).toEqual({});
    approveRequest.flush({ memberId: 21, accountStatus: 'ACTIVE', memberType: 'STUDENT', roles: ['ROLE_STUDENT'], approvedAt: '2026-06-25T12:30:00', message: 'Approved.' });
    await expect(approvePromise).resolves.toMatchObject({ accountStatus: 'ACTIVE' });

    const rejectPromise = adminService.rejectMemberRequest(22);
    const rejectRequest = httpTestingController.expectOne('/api/v1/admin/member-requests/22/reject');
    expect(rejectRequest.request.method).toBe('POST');
    expect(rejectRequest.request.body).toEqual({});
    rejectRequest.flush({ memberId: 22, accountStatus: 'REJECTED', memberType: 'STUDENT', roles: ['ROLE_STUDENT'], approvedAt: null, message: 'Rejected.' });
    await expect(rejectPromise).resolves.toMatchObject({ accountStatus: 'REJECTED' });
  });

  it('posts manual FATA sync actions to the admin endpoint', async () => {
    const promise = adminService.syncFataSource('FATA_SALA_2025_2026');

    const request = httpTestingController.expectOne('/api/v1/admin/fata/sync/FATA_SALA_2025_2026');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({});
    expect(request.request.headers.get('Authorization')).toBe('Bearer access-token');
    request.flush({
      syncRunId: 9,
      snapshotId: 10,
      sourceCode: 'FATA_SALA_2025_2026',
      status: 'SUCCEEDED',
      startedAt: '2026-07-08T10:00:00',
      finishedAt: '2026-07-08T10:02:00',
      entriesImported: 24
    });

    await expect(promise).resolves.toMatchObject({ sourceCode: 'FATA_SALA_2025_2026', status: 'SUCCEEDED' });
  });

  it('manages FATA source administration endpoints', async () => {
    const listPromise = adminService.listFataSources();

    const listRequest = httpTestingController.expectOne('/api/v1/admin/fata/sources');
    expect(listRequest.request.method).toBe('GET');
    listRequest.flush([
      {
        sourceCode: 'FATA_SALA_2025_2026',
        sourceName: 'Sala',
        seasonLabel: '2025-2026',
        competitionType: 'SALA',
        sourceUrl: 'https://resultados.fatarco.es/2026/raus.php',
        active: true,
        syncSupported: true,
        latestSyncRunId: 11,
        latestSyncStatus: 'SUCCEEDED',
        latestSyncStartedAt: '2026-07-08T10:00:00',
        latestSyncFinishedAt: '2026-07-08T10:02:00',
        latestSuccessfulSyncFinishedAt: '2026-07-08T10:02:00',
        latestSnapshotFetchedAt: '2026-07-08T10:02:00',
        latestEntryCount: 24,
        latestSyncErrorMessage: null,
        recentRuns: []
      }
    ]);
    await expect(listPromise).resolves.toHaveLength(1);

    const createPromise = adminService.createFataSource({
      name: 'Liga andaluza',
      seasonLabel: '2027',
      competitionType: 'AIRE_LIBRE',
      sourceUrl: 'https://resultados.fatarco.es/2027/resultados.php',
      active: true
    });

    const createRequest = httpTestingController.expectOne('/api/v1/admin/fata/sources');
    expect(createRequest.request.method).toBe('POST');
    expect(createRequest.request.body).toEqual({
      name: 'Liga andaluza',
      seasonLabel: '2027',
      competitionType: 'AIRE_LIBRE',
      sourceUrl: 'https://resultados.fatarco.es/2027/resultados.php',
      active: true
    });
    createRequest.flush({
      sourceCode: 'FATA_AIRE_LIBRE_2027_LIGA_ANDALUZA',
      sourceName: 'Liga andaluza',
      seasonLabel: '2027',
      competitionType: 'AIRE_LIBRE',
      sourceUrl: 'https://resultados.fatarco.es/2027/resultados.php',
      active: true,
      syncSupported: true,
      latestSyncRunId: null,
      latestSyncStatus: null,
      latestSyncStartedAt: null,
      latestSyncFinishedAt: null,
      latestSuccessfulSyncFinishedAt: null,
      latestSnapshotFetchedAt: null,
      latestEntryCount: null,
      latestSyncErrorMessage: null,
      recentRuns: []
    });
    await expect(createPromise).resolves.toMatchObject({ sourceCode: 'FATA_AIRE_LIBRE_2027_LIGA_ANDALUZA' });

    const togglePromise = adminService.updateFataSourceActivation('FATA_SALA_2025_2026', false);

    const toggleRequest = httpTestingController.expectOne('/api/v1/admin/fata/sources/FATA_SALA_2025_2026/activation');
    expect(toggleRequest.request.method).toBe('PATCH');
    expect(toggleRequest.request.body).toEqual({ active: false });
    toggleRequest.flush({
      sourceCode: 'FATA_SALA_2025_2026',
      sourceName: 'Sala',
      seasonLabel: '2025-2026',
      competitionType: 'SALA',
      sourceUrl: 'https://resultados.fatarco.es/2026/raus.php',
      active: false,
      syncSupported: true,
      latestSyncRunId: 11,
      latestSyncStatus: 'SUCCEEDED',
      latestSyncStartedAt: '2026-07-08T10:00:00',
      latestSyncFinishedAt: '2026-07-08T10:02:00',
      latestSuccessfulSyncFinishedAt: '2026-07-08T10:02:00',
      latestSnapshotFetchedAt: '2026-07-08T10:02:00',
      latestEntryCount: 24,
      latestSyncErrorMessage: null,
      recentRuns: []
    });
    await expect(togglePromise).resolves.toMatchObject({ active: false });
  });
});
