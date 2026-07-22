import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree } from '@angular/router';
import { vi } from 'vitest';

import { adminGuard, authGuard, guestOnlyGuard, monitorOrAdminGuard } from './auth.guard';
import { AuthStateService } from './auth-state.service';

describe('authGuard', () => {
  const createUrlTree = vi.fn((commands: unknown[], extras?: { queryParams?: Record<string, string> }) => ({
    commands,
    queryParams: extras?.queryParams ?? {}
  }) as unknown as UrlTree);

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        {
          provide: AuthStateService,
          useValue: {
            isAuthenticated: vi.fn(),
            member: vi.fn()
          }
        },
        {
          provide: Router,
          useValue: {
            createUrlTree
          }
        }
      ]
    });

    createUrlTree.mockClear();
  });

  afterEach(() => {
    TestBed.resetTestingModule();
  });

  it('redirects anonymous users to login and preserves the attempted URL', () => {
    const authState = TestBed.inject(AuthStateService);
    vi.mocked(authState.isAuthenticated).mockReturnValue(false);

    const result = TestBed.runInInjectionContext(() =>
      authGuard({} as ActivatedRouteSnapshot, { url: '/member/profile?tab=security' } as RouterStateSnapshot)
    );

    expect(result).toEqual({
      commands: ['/login'],
      queryParams: {
        redirectTo: '/member/profile?tab=security'
      }
    });
  });

  it('allows authenticated users to continue to protected routes', () => {
    const authState = TestBed.inject(AuthStateService);
    vi.mocked(authState.isAuthenticated).mockReturnValue(true);

    const result = TestBed.runInInjectionContext(() =>
      authGuard({} as ActivatedRouteSnapshot, { url: '/member/profile' } as RouterStateSnapshot)
    );

    expect(result).toBe(true);
    expect(createUrlTree).not.toHaveBeenCalled();
  });

  it('redirects anonymous users who try to open palmares to login with redirect intent', () => {
    const authState = TestBed.inject(AuthStateService);
    vi.mocked(authState.isAuthenticated).mockReturnValue(false);

    const result = TestBed.runInInjectionContext(() =>
      authGuard({} as ActivatedRouteSnapshot, { url: '/palmares' } as RouterStateSnapshot)
    );

    expect(result).toEqual({
      commands: ['/login'],
      queryParams: {
        redirectTo: '/palmares'
      }
    });
  });

  it('redirects authenticated users away from the guest-only login route', () => {
    const authState = TestBed.inject(AuthStateService);
    vi.mocked(authState.isAuthenticated).mockReturnValue(true);
    vi.mocked(authState.member).mockReturnValue({ roles: ['ROLE_STUDENT'] } as never);

    const result = TestBed.runInInjectionContext(() => guestOnlyGuard({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot));

    expect(result).toEqual({
      commands: ['/'],
      queryParams: {}
    });
  });

  it('redirects authenticated admins away from the guest-only login route to /admin', () => {
    const authState = TestBed.inject(AuthStateService);
    vi.mocked(authState.isAuthenticated).mockReturnValue(true);
    vi.mocked(authState.member).mockReturnValue({ roles: ['ROLE_ADMIN'] } as never);

    const result = TestBed.runInInjectionContext(() => guestOnlyGuard({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot));

    expect(result).toEqual({
      commands: ['/admin'],
      queryParams: {}
    });
  });

  it('allows admin users into admin-only routes', () => {
    const authState = TestBed.inject(AuthStateService);
    vi.mocked(authState.isAuthenticated).mockReturnValue(true);
    vi.mocked(authState.member).mockReturnValue({ roles: ['ROLE_ADMIN'] } as never);

    const result = TestBed.runInInjectionContext(() => adminGuard({} as ActivatedRouteSnapshot, { url: '/admin' } as RouterStateSnapshot));

    expect(result).toBe(true);
  });

  it('redirects non-admin users away from admin-only routes', () => {
    const authState = TestBed.inject(AuthStateService);
    vi.mocked(authState.isAuthenticated).mockReturnValue(true);
    vi.mocked(authState.member).mockReturnValue({ roles: ['ROLE_STUDENT'] } as never);

    const result = TestBed.runInInjectionContext(() => adminGuard({} as ActivatedRouteSnapshot, { url: '/admin' } as RouterStateSnapshot));

    expect(result).toEqual({
      commands: ['/'],
      queryParams: {}
    });
  });

  it('allows monitor users into classes creation routes', () => {
    const authState = TestBed.inject(AuthStateService);
    vi.mocked(authState.isAuthenticated).mockReturnValue(true);
    vi.mocked(authState.member).mockReturnValue({ roles: ['ROLE_MONITOR'] } as never);

    const result = TestBed.runInInjectionContext(() =>
      monitorOrAdminGuard({} as ActivatedRouteSnapshot, { url: '/classes/create' } as RouterStateSnapshot)
    );

    expect(result).toBe(true);
  });

  it('redirects students away from classes creation routes', () => {
    const authState = TestBed.inject(AuthStateService);
    vi.mocked(authState.isAuthenticated).mockReturnValue(true);
    vi.mocked(authState.member).mockReturnValue({ roles: ['ROLE_STUDENT'] } as never);

    const result = TestBed.runInInjectionContext(() =>
      monitorOrAdminGuard({} as ActivatedRouteSnapshot, { url: '/classes/create' } as RouterStateSnapshot)
    );

    expect(result).toEqual({
      commands: ['/classes'],
      queryParams: {}
    });
  });
});
