import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { vi } from 'vitest';

import { APP_ENVIRONMENT } from '../config/app-environment.token';
import { AUTH_STORAGE_KEY, AuthStorageService } from './auth-storage.service';
import { authTokenInterceptor } from './auth.interceptor';
import { AuthService } from './auth.service';
import { AuthStateService } from './auth-state.service';

describe('authTokenInterceptor', () => {
  let httpClient: HttpClient;
  let httpTestingController: HttpTestingController;
  let authState: AuthStateService;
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
            apiBaseUrl: '/api/v1'
          }
        },
        {
          provide: Router,
          useValue: router
        }
      ]
    });

    httpClient = TestBed.inject(HttpClient);
    httpTestingController = TestBed.inject(HttpTestingController);
    authState = TestBed.inject(AuthStateService);
  });

  afterEach(() => {
    try {
      httpTestingController.verify();
    } finally {
      localStorage.clear();
      TestBed.resetTestingModule();
    }
  });

  it('refreshes the session once and retries the original request with the rotated token', async () => {
    authState.setTokens({
      accessToken: 'expired-access-token',
      refreshToken: 'refresh-token',
      tokenType: 'Bearer',
      expiresIn: 900,
      accountStatus: 'ACTIVE'
    });

    const requestPromise = firstValueFrom(httpClient.get('/api/v1/members/me'));

    const initialRequest = httpTestingController.expectOne('/api/v1/members/me');
    expect(initialRequest.request.headers.get('Authorization')).toBe('Bearer expired-access-token');
    initialRequest.flush(
      {
        message: 'Authentication is required.'
      },
      {
        status: 401,
        statusText: 'Unauthorized'
      }
    );

    const refreshRequest = httpTestingController.expectOne('/api/v1/auth/refresh');
    expect(refreshRequest.request.method).toBe('POST');
    expect(refreshRequest.request.body).toEqual({ refreshToken: 'refresh-token' });
    expect(refreshRequest.request.headers.has('Authorization')).toBe(false);
    refreshRequest.flush({
      accessToken: 'rotated-access-token',
      refreshToken: 'rotated-refresh-token',
      tokenType: 'Bearer',
      expiresIn: 900,
      accountStatus: 'ACTIVE',
      message: 'Token refreshed.'
    });

    await settleHttpChain();

    const retriedRequest = httpTestingController.expectOne('/api/v1/members/me');
    expect(retriedRequest.request.headers.get('Authorization')).toBe('Bearer rotated-access-token');
    retriedRequest.flush({ id: 7 });

    await expect(requestPromise).resolves.toEqual({ id: 7 });
    expect(authState.accessToken()).toBe('rotated-access-token');
    expect(authState.refreshToken()).toBe('rotated-refresh-token');
    expect(JSON.parse(localStorage.getItem(AUTH_STORAGE_KEY) ?? 'null')?.tokens?.refreshToken).toBe('rotated-refresh-token');
  });

  it('clears the local session and redirects when refresh is rejected as invalid', async () => {
    authState.setTokens({
      accessToken: 'expired-access-token',
      refreshToken: 'refresh-token',
      tokenType: 'Bearer',
      expiresIn: 900,
      accountStatus: 'ACTIVE'
    });

    const requestPromise = firstValueFrom(httpClient.get('/api/v1/members/me'));

    httpTestingController.expectOne('/api/v1/members/me').flush(
      {
        message: 'Authentication is required.'
      },
      {
        status: 401,
        statusText: 'Unauthorized'
      }
    );

    const refreshRequest = httpTestingController.expectOne('/api/v1/auth/refresh');
    refreshRequest.flush(
      {
        message: 'Refresh token invalid.'
      },
      {
        status: 401,
        statusText: 'Unauthorized'
      }
    );

    await expect(requestPromise).rejects.toMatchObject({ status: 401 });
    expect(authState.isAuthenticated()).toBe(false);
    expect(localStorage.getItem(AUTH_STORAGE_KEY)).toBeNull();
    expect(router.navigateByUrl).toHaveBeenCalledWith('/login');
  });

  it('clears the session and redirects when refresh fails before the retry can happen', async () => {
    authState.setTokens({
      accessToken: 'expired-access-token',
      refreshToken: 'refresh-token',
      tokenType: 'Bearer',
      expiresIn: 900,
      accountStatus: 'ACTIVE'
    });

    const requestPromise = firstValueFrom(httpClient.get('/api/v1/members/me'));

    httpTestingController.expectOne('/api/v1/members/me').flush(
      {
        message: 'Authentication is required.'
      },
      {
        status: 401,
        statusText: 'Unauthorized'
      }
    );

    httpTestingController.expectOne('/api/v1/auth/refresh').flush(
      {
        message: 'Temporary outage.'
      },
      {
        status: 503,
        statusText: 'Service Unavailable'
      }
    );

    await expect(requestPromise).rejects.toMatchObject({ status: 503 });
    expect(authState.isAuthenticated()).toBe(false);
    expect(localStorage.getItem(AUTH_STORAGE_KEY)).toBeNull();
    expect(router.navigateByUrl).toHaveBeenCalledWith('/login');
  });

  it('clears the session and redirects when the retried request still returns an auth failure', async () => {
    authState.setTokens({
      accessToken: 'expired-access-token',
      refreshToken: 'refresh-token',
      tokenType: 'Bearer',
      expiresIn: 900,
      accountStatus: 'ACTIVE'
    });

    const requestPromise = firstValueFrom(httpClient.get('/api/v1/members/me'));

    httpTestingController.expectOne('/api/v1/members/me').flush(
      {
        message: 'Authentication is required.'
      },
      {
        status: 401,
        statusText: 'Unauthorized'
      }
    );

    httpTestingController.expectOne('/api/v1/auth/refresh').flush({
      accessToken: 'rotated-access-token',
      refreshToken: 'rotated-refresh-token',
      tokenType: 'Bearer',
      expiresIn: 900,
      accountStatus: 'ACTIVE',
      message: 'Token refreshed.'
    });

    await settleHttpChain();

    const retriedRequest = httpTestingController.expectOne('/api/v1/members/me');
    retriedRequest.flush(
      {
        message: 'Authentication is required.'
      },
      {
        status: 403,
        statusText: 'Forbidden'
      }
    );

    await expect(requestPromise).rejects.toMatchObject({ status: 403 });
    expect(authState.isAuthenticated()).toBe(false);
    expect(localStorage.getItem(AUTH_STORAGE_KEY)).toBeNull();
    expect(router.navigateByUrl).toHaveBeenCalledWith('/login');
  });
});

async function settleHttpChain(): Promise<void> {
  await Promise.resolve();
  await Promise.resolve();
}
