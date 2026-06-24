import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree } from '@angular/router';
import { vi } from 'vitest';

import { authGuard, guestOnlyGuard } from './auth.guard';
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
            isAuthenticated: vi.fn()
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

  it('redirects authenticated users away from the guest-only login route', () => {
    const authState = TestBed.inject(AuthStateService);
    vi.mocked(authState.isAuthenticated).mockReturnValue(true);

    const result = TestBed.runInInjectionContext(() => guestOnlyGuard({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot));

    expect(result).toEqual({
      commands: ['/member/profile'],
      queryParams: {}
    });
  });
});
