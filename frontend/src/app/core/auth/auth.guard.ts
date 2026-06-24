import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { AuthStateService } from './auth-state.service';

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

  return inject(Router).createUrlTree(['/member/profile']);
};
