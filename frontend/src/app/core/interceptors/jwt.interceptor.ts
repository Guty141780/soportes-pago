import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';

import { environment } from '../../../environments/environment';
import { AuthService } from '../services/auth';

export const jwtInterceptor: HttpInterceptorFn = (request, next) => {
  const authService = inject(AuthService);
  const router = inject(Router);
  const token = authService.getToken();
  const isApiRequest = request.url.startsWith(environment.apiUrl);
  const isLoginRequest = request.url.endsWith('/auth/login');

  const handledRequest =
    token && isApiRequest
      ? request.clone({
      setHeaders: {
        Authorization: `Bearer ${token}`,
      },
        })
      : request;

  return next(handledRequest).pipe(
    catchError((error: unknown) => {
      if (
        error instanceof HttpErrorResponse &&
        Boolean(token) &&
        isApiRequest &&
        !isLoginRequest &&
        (error.status === 401 || error.status === 403)
      ) {
        authService.logout();
        void router.navigateByUrl('/admin/login');
      }

      return throwError(() => error);
    }),
  );
};
