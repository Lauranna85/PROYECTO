import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { AuthStateService } from './auth-state.service';
import { isAdminRole, isMonitorOrAdminRole, resolveDefaultRouteForRoles } from '../../shared/utils/role-policies';

export const authGuard: CanActivateFn = (_route, state) => {
  const authState = inject(AuthStateService);

  if (authState.isAuthenticated()) {
    return true;
  }

  return inject(Router).createUrlTree(['/login'], {
    queryParams: {
      redirectTo: state.url
    }
  });
};

export const guestOnlyGuard: CanActivateFn = () => {
  const authState = inject(AuthStateService);

  if (!authState.isAuthenticated()) {
    return true;
  }

  return inject(Router).createUrlTree([resolveDefaultRouteForRoles(authState.member()?.roles)]);
};

export const adminGuard: CanActivateFn = (_route, state) => {
  const authState = inject(AuthStateService);
  const router = inject(Router);

  if (!authState.isAuthenticated()) {
    return router.createUrlTree(['/login'], {
      queryParams: {
        redirectTo: state.url
      }
    });
  }

  if (isAdminRole(authState.member()?.roles)) {
    return true;
  }

  return router.createUrlTree(['/']);
};

export const monitorOrAdminGuard: CanActivateFn = (_route, state) => {
  const authState = inject(AuthStateService);
  const router = inject(Router);

  if (!authState.isAuthenticated()) {
    return router.createUrlTree(['/login'], {
      queryParams: {
        redirectTo: state.url
      }
    });
  }

  if (isMonitorOrAdminRole(authState.member()?.roles)) {
    return true;
  }

  return router.createUrlTree(['/classes']);
};
