import { HttpContextToken, HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, from, switchMap, throwError } from 'rxjs';

import { APP_ENVIRONMENT } from '../config/app-environment.token';
import { AuthService } from './auth.service';
import { AuthStateService } from './auth-state.service';

const AUTH_RETRY_CONTEXT = new HttpContextToken<boolean>(() => false);

export const authTokenInterceptor: HttpInterceptorFn = (request, next) => {
  const environment = inject(APP_ENVIRONMENT);
  const authService = inject(AuthService);
  const authState = inject(AuthStateService);
  const accessToken = authState.accessToken();

  if (!request.url.startsWith(environment.apiBaseUrl) || isAuthLifecycleRequest(request.url, environment.apiBaseUrl)) {
    return next(request);
  }

  const authenticatedRequest = !accessToken
    ? request
    : request.clone({
        setHeaders: {
          Authorization: `Bearer ${accessToken}`
        }
      });

  return next(authenticatedRequest).pipe(
    catchError((error: unknown) => {
      if (!(error instanceof HttpErrorResponse) || error.status !== 401 || !accessToken || request.context.get(AUTH_RETRY_CONTEXT)) {
        return throwError(() => error);
      }

      return from(authService.refreshSession(accessToken)).pipe(
        catchError((refreshError: unknown) =>
          from(authService.handleExpiredSession()).pipe(switchMap(() => throwError(() => refreshError)))
        ),
        switchMap((refreshed) => {
          const refreshedAccessToken = authState.accessToken();

          if (!refreshed || !refreshedAccessToken) {
            return from(authService.handleExpiredSession()).pipe(switchMap(() => throwError(() => error)));
          }

          return next(
            request.clone({
              context: request.context.set(AUTH_RETRY_CONTEXT, true),
              setHeaders: {
                Authorization: `Bearer ${refreshedAccessToken}`
              }
            })
          ).pipe(
            catchError((retryError: unknown) => {
              if (!(retryError instanceof HttpErrorResponse) || ![401, 403].includes(retryError.status)) {
                return throwError(() => retryError);
              }

              return from(authService.handleExpiredSession()).pipe(switchMap(() => throwError(() => retryError)));
            })
          );
        })
      );
    })
  );
};

function isAuthLifecycleRequest(requestUrl: string, apiBaseUrl: string): boolean {
  const authLifecyclePaths = ['/auth/login', '/auth/register', '/auth/refresh', '/auth/logout'];

  return authLifecyclePaths.some((path) => requestUrl === `${apiBaseUrl}${path}`);
}
