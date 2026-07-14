import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { vi } from 'vitest';

import { APP_ENVIRONMENT } from '../config/app-environment.token';
import { AUTH_STORAGE_KEY, AuthStorageService } from './auth-storage.service';
import { authTokenInterceptor } from './auth.interceptor';
import { MemberProfile } from './auth.models';
import { AuthService } from './auth.service';
import { AuthStateService } from './auth-state.service';

const persistedSession = {
  tokens: {
    accessToken: 'persisted-access-token',
    refreshToken: 'persisted-refresh-token',
    tokenType: 'Bearer',
    expiresIn: 900,
    accountStatus: 'ACTIVE'
  },
  member: null
};

const memberProfile: MemberProfile = {
  id: 7,
  firstName: 'Alex',
  lastName: 'Member',
  email: 'member@example.com',
  phone: '555-0100',
  birthDate: '1995-07-03',
  dni: '12345678A',
  licenseNumber: 'LIC-2026-01',
  licenseExpiryDate: '2026-12-31',
  accountStatus: 'ACTIVE',
  memberType: 'STUDENT',
  bowType: 'RECURVE',
  bowCategory: 'SENIOR',
  competitionCategory: 'CLUB',
  roles: ['ROLE_STUDENT']
};

describe('AuthService', () => {
  let authService: AuthService;
  let authState: AuthStateService;
  let httpTestingController: HttpTestingController;
  let router: { navigateByUrl: ReturnType<typeof vi.fn> };

  beforeEach(() => {
    localStorage.clear();
    router = {
      navigateByUrl: vi.fn().mockResolvedValue(true)
    };

    TestBed.configureTestingModule({
      providers: [
        AuthStorageService,
        AuthStateService,
        AuthService,
        provideHttpClient(withInterceptors([authTokenInterceptor])),
        provideHttpClientTesting(),
        {
          provide: APP_ENVIRONMENT,
          useValue: {
            production: false,
            apiBaseUrl: 'http://localhost:8080/api/v1'
          }
        },
        {
          provide: Router,
          useValue: router
        }
      ]
    });

    authService = TestBed.inject(AuthService);
    authState = TestBed.inject(AuthStateService);
    httpTestingController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    try {
      httpTestingController.verify();
    } finally {
      localStorage.clear();
      TestBed.resetTestingModule();
    }
  });

  it('authenticates the session after login and loads the member profile', async () => {
    const loginPromise = authService.login({
      email: 'member@example.com',
      password: 'Secret123!'
    });

    const loginRequest = httpTestingController.expectOne('http://localhost:8080/api/v1/auth/login');
    expect(loginRequest.request.method).toBe('POST');
    expect(loginRequest.request.body).toEqual({
      email: 'member@example.com',
      password: 'Secret123!'
    });
    loginRequest.flush({
      accessToken: 'access-token',
      refreshToken: 'refresh-token',
      tokenType: 'Bearer',
      expiresIn: 900,
      accountStatus: 'ACTIVE',
      message: 'Login successful.'
    });

    await Promise.resolve();

    const memberRequest = httpTestingController.expectOne('http://localhost:8080/api/v1/members/me');
    expect(memberRequest.request.method).toBe('GET');
    expect(memberRequest.request.headers.get('Authorization')).toBe('Bearer access-token');
    memberRequest.flush(memberProfile);

    await expect(loginPromise).resolves.toEqual(memberProfile);

    expect(authState.isAuthenticated()).toBe(true);
    expect(authState.member()).toEqual(memberProfile);
    expect(JSON.parse(localStorage.getItem(AUTH_STORAGE_KEY) ?? 'null')?.tokens?.accessToken).toBe('access-token');
  });

  it('submits public registration without authenticating the session', async () => {
    const registerPromise = authService.register({
      firstName: 'Alice',
      lastName: 'Archer',
      email: 'alice@example.com',
      password: 'PlainPassword1!',
      phone: '600123123',
      birthDate: '2000-01-01',
      dni: '12345678A',
      licenseNumber: 'LIC-9',
      licenseExpiryDate: '2030-06-01',
      memberType: 'STUDENT',
      bowType: null,
      bowCategory: null,
      competitionCategory: null
    });

    const registerRequest = httpTestingController.expectOne('http://localhost:8080/api/v1/auth/register');
    expect(registerRequest.request.method).toBe('POST');
    expect(registerRequest.request.headers.has('Authorization')).toBe(false);
    registerRequest.flush({
      memberId: 42,
      email: 'alice@example.com',
      accountStatus: 'PENDING_APPROVAL',
      memberType: 'STUDENT',
      roles: ['ROLE_STUDENT'],
      message: 'Registration request submitted successfully.'
    });

    await expect(registerPromise).resolves.toMatchObject({
      memberId: 42,
      accountStatus: 'PENDING_APPROVAL'
    });
    expect(authState.isAuthenticated()).toBe(false);
    expect(authState.member()).toBeNull();
    expect(localStorage.getItem(AUTH_STORAGE_KEY)).toBeNull();
  });

  it('clears an invalid persisted session during initialization', async () => {
    writePersistedSession();

    const initializePromise = authService.initialize();

    await Promise.resolve();

    const memberRequest = httpTestingController.expectOne('http://localhost:8080/api/v1/members/me');
    expect(memberRequest.request.headers.get('Authorization')).toBe('Bearer persisted-access-token');
    memberRequest.flush(
      {
        message: 'Authentication is required to access this resource.'
      },
      {
        status: 401,
        statusText: 'Unauthorized'
      }
    );

    const refreshRequest = httpTestingController.expectOne('http://localhost:8080/api/v1/auth/refresh');
    expect(refreshRequest.request.method).toBe('POST');
    expect(refreshRequest.request.body).toEqual({ refreshToken: 'persisted-refresh-token' });
    refreshRequest.flush(
      {
        message: 'Refresh token invalid.'
      },
      {
        status: 401,
        statusText: 'Unauthorized'
      }
    );

    await initializePromise;

    expect(authState.isAuthenticated()).toBe(false);
    expect(localStorage.getItem(AUTH_STORAGE_KEY)).toBeNull();
  });

  it('keeps the persisted session during initialization when the backend is temporarily unavailable', async () => {
    writePersistedSession();

    const initializePromise = authService.initialize();

    await Promise.resolve();

    const memberRequest = httpTestingController.expectOne('http://localhost:8080/api/v1/members/me');
    expect(memberRequest.request.headers.get('Authorization')).toBe('Bearer persisted-access-token');
    memberRequest.flush(
      {
        message: 'Temporary outage.'
      },
      {
        status: 503,
        statusText: 'Service Unavailable'
      }
    );

    await expect(initializePromise).resolves.toBeUndefined();

    expect(authState.isAuthenticated()).toBe(true);
    expect(authState.member()).toBeNull();
    expect(JSON.parse(localStorage.getItem(AUTH_STORAGE_KEY) ?? 'null')).toEqual(persistedSession);
  });

  it.each([401, 403])(
    'clears the authenticated session when profile bootstrap returns %s after a successful login',
    async (status) => {
      const loginPromise = authService.login({
        email: 'member@example.com',
        password: 'Secret123!'
      });

      httpTestingController.expectOne('http://localhost:8080/api/v1/auth/login').flush({
        accessToken: 'access-token',
        refreshToken: 'refresh-token',
        tokenType: 'Bearer',
        expiresIn: 900,
        accountStatus: 'ACTIVE',
        message: 'Login successful.'
      });

      await Promise.resolve();

      const memberRequest = httpTestingController.expectOne('http://localhost:8080/api/v1/members/me');
      memberRequest.flush(
        {
          message: 'Authentication is required to access this resource.'
        },
        {
          status,
          statusText: status === 401 ? 'Unauthorized' : 'Forbidden'
        }
      );

      if (status === 401) {
        const refreshRequest = httpTestingController.expectOne('http://localhost:8080/api/v1/auth/refresh');
        expect(refreshRequest.request.method).toBe('POST');
        expect(refreshRequest.request.body).toEqual({ refreshToken: 'refresh-token' });
        refreshRequest.flush(
          {
            message: 'Refresh token invalid.'
          },
          {
            status: 401,
            statusText: 'Unauthorized'
          }
        );
      }

      await expect(loginPromise).rejects.toMatchObject({ status });

      expect(authState.isAuthenticated()).toBe(false);
      expect(authState.member()).toBeNull();
      expect(localStorage.getItem(AUTH_STORAGE_KEY)).toBeNull();
    }
  );

  it('calls backend logout before clearing the local session', async () => {
    authState.setTokens({
      accessToken: 'access-token',
      refreshToken: 'refresh-token',
      tokenType: 'Bearer',
      expiresIn: 900,
      accountStatus: 'ACTIVE'
    });

    const logoutPromise = authService.logout();

    const logoutRequest = httpTestingController.expectOne('http://localhost:8080/api/v1/auth/logout');
    expect(logoutRequest.request.method).toBe('POST');
    expect(logoutRequest.request.body).toEqual({ refreshToken: 'refresh-token' });
    expect(logoutRequest.request.headers.has('Authorization')).toBe(false);
    logoutRequest.flush(null, { status: 204, statusText: 'No Content' });

    await expect(logoutPromise).resolves.toBeUndefined();

    expect(authState.isAuthenticated()).toBe(false);
    expect(localStorage.getItem(AUTH_STORAGE_KEY)).toBeNull();
    expect(router.navigateByUrl).toHaveBeenCalledWith('/login');
  });

  it('clears the local session even when backend logout fails', async () => {
    authState.setTokens({
      accessToken: 'access-token',
      refreshToken: 'refresh-token',
      tokenType: 'Bearer',
      expiresIn: 900,
      accountStatus: 'ACTIVE'
    });

    const logoutPromise = authService.logout();

    const logoutRequest = httpTestingController.expectOne('http://localhost:8080/api/v1/auth/logout');
    logoutRequest.flush(
      {
        message: 'Temporary outage.'
      },
      {
        status: 503,
        statusText: 'Service Unavailable'
      }
    );

    await expect(logoutPromise).resolves.toBeUndefined();

    expect(authState.isAuthenticated()).toBe(false);
    expect(localStorage.getItem(AUTH_STORAGE_KEY)).toBeNull();
    expect(router.navigateByUrl).toHaveBeenCalledWith('/login');
  });

  it('keeps the authenticated session when profile bootstrap fails after a successful login for a transient reason', async () => {
    const loginPromise = authService.login({
      email: 'member@example.com',
      password: 'Secret123!'
    });

    httpTestingController.expectOne('http://localhost:8080/api/v1/auth/login').flush({
      accessToken: 'access-token',
      refreshToken: 'refresh-token',
      tokenType: 'Bearer',
      expiresIn: 900,
      accountStatus: 'ACTIVE',
      message: 'Login successful.'
    });

    await Promise.resolve();

    const memberRequest = httpTestingController.expectOne('http://localhost:8080/api/v1/members/me');
    memberRequest.flush(
      {
        message: 'Temporary outage.'
      },
      {
        status: 503,
        statusText: 'Service Unavailable'
      }
    );

    await expect(loginPromise).rejects.toMatchObject({ status: 503 });

    expect(authState.isAuthenticated()).toBe(true);
    expect(authState.member()).toBeNull();
    expect(JSON.parse(localStorage.getItem(AUTH_STORAGE_KEY) ?? 'null')?.tokens?.accessToken).toBe('access-token');
  });

  function writePersistedSession(): void {
    localStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(persistedSession));
  }
});
