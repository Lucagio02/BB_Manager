import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, from, switchMap, throwError } from 'rxjs';
import { AuthService } from '../services/auth.service';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);

  // Allega il token JWT solo per chiamate verso il backend API
  if (!req.url.startsWith('http://localhost:8080/api/')) {
    return next(req);
  }

  return from(authService.ensureValidToken()).pipe(
    switchMap((token) => {
      const authReq = token
        ? req.clone({
            setHeaders: {
              Authorization: `Bearer ${token}`
            }
          })
        : req;

      return next(authReq).pipe(
        catchError((error: HttpErrorResponse) => {
          if (error.status === 401 && authService.isAuthenticated()) {
            authService.login();
          }
          return throwError(() => error);
        })
      );
    })
  );
};
