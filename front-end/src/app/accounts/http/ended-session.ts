import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { tap } from 'rxjs';
import { Session } from '../session';

/** The back-end forgets a session after a while or when it restarts: the person is then asked to sign in again. */
export const endedSession: HttpInterceptorFn = (request, next) => {
  const session = inject(Session);
  return next(request).pipe(
    tap({
      error: (response: HttpErrorResponse) => {
        if (response.status !== 401) return;
        if (request.method === 'GET') session.endedWhileReading();
        else session.ended();
      },
    }),
  );
};
