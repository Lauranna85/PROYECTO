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
