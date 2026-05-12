import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';
import { catchError, throwError } from 'rxjs';

export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const snackBar = inject(MatSnackBar);
  return next(req).pipe(
    catchError(err => {
      // status 0 = cancelled/network — happens when navigating away mid-request; don't show snackbar
      if (err.status > 0 && err.status >= 400) {
        const msg = err.error?.error ?? err.error?.message ?? `Error ${err.status}`;
        snackBar.open(msg, 'Dismiss', { duration: 5000, panelClass: 'error-snack' });
      }
      return throwError(() => err);
    })
  );
};
