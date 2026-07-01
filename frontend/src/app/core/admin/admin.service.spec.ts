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
            apiBaseUrl: 'http://localhost:8080/api/v1'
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

    const request = httpTestingController.expectOne('http://localhost:8080/api/v1/admin/member-requests/pending');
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

    const summaryRequest = httpTestingController.expectOne('http://localhost:8080/api/v1/admin/members/summary');
    expect(summaryRequest.request.method).toBe('GET');
    summaryRequest.flush({ totalMembers: 14, activeMembers: 11 });

    await expect(summaryPromise).resolves.toMatchObject({ totalMembers: 14, activeMembers: 11 });

    const membersPromise = adminService.listMembers('Alice Archer');

    const membersRequest = httpTestingController.expectOne('http://localhost:8080/api/v1/members?q=Alice%20Archer');
    expect(membersRequest.request.method).toBe('GET');
    membersRequest.flush([
      {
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
      }
    ]);

    await expect(membersPromise).resolves.toHaveLength(1);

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

    const updateRequest = httpTestingController.expectOne('http://localhost:8080/api/v1/admin/members/7');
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

    const deletePromise = adminService.deleteMember(7);

    const deleteRequest = httpTestingController.expectOne('http://localhost:8080/api/v1/admin/members/7');
    expect(deleteRequest.request.method).toBe('DELETE');
    deleteRequest.flush({ memberId: 7, accountStatus: 'DISABLED', message: 'Removed.' });

    await expect(deletePromise).resolves.toMatchObject({ accountStatus: 'DISABLED' });

    const reservationsPromise = adminService.listReservations();

    const reservationsRequest = httpTestingController.expectOne('http://localhost:8080/api/v1/admin/reservations');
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
  });

  it('posts approval and rejection actions to the backend', async () => {
    const approvePromise = adminService.approveMemberRequest(21);
    const approveRequest = httpTestingController.expectOne('http://localhost:8080/api/v1/admin/member-requests/21/approve');
    expect(approveRequest.request.method).toBe('POST');
    expect(approveRequest.request.body).toEqual({});
    approveRequest.flush({ memberId: 21, accountStatus: 'ACTIVE', memberType: 'STUDENT', roles: ['ROLE_STUDENT'], approvedAt: '2026-06-25T12:30:00', message: 'Approved.' });
    await expect(approvePromise).resolves.toMatchObject({ accountStatus: 'ACTIVE' });

    const rejectPromise = adminService.rejectMemberRequest(22);
    const rejectRequest = httpTestingController.expectOne('http://localhost:8080/api/v1/admin/member-requests/22/reject');
    expect(rejectRequest.request.method).toBe('POST');
    expect(rejectRequest.request.body).toEqual({});
    rejectRequest.flush({ memberId: 22, accountStatus: 'REJECTED', memberType: 'STUDENT', roles: ['ROLE_STUDENT'], approvedAt: null, message: 'Rejected.' });
    await expect(rejectPromise).resolves.toMatchObject({ accountStatus: 'REJECTED' });
  });
});
