import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Observable, catchError, map, of, throwError } from 'rxjs';
import { Sessions } from '../ports/sessions';

@Injectable()
export class HttpSessions implements Sessions {
  private readonly http = inject(HttpClient);

  current(): Observable<string | null> {
    return this.http.get<{ username: string }>('api/session').pipe(
      map((session) => session.username),
      whenRefused(null),
    );
  }

  signIn(username: string, password: string): Observable<boolean> {
    return this.http.post('api/login', new HttpParams({ fromObject: { username, password } })).pipe(
      map(() => true),
      whenRefused(false),
    );
  }

  signOut(): Observable<null> {
    return this.http.post<null>('api/logout', null);
  }
}

/** A 401 is an answer of the back-end, not a failure. */
function whenRefused<T, R>(answer: R) {
  return catchError<T, Observable<R>>((response: HttpErrorResponse) =>
    response.status === 401 ? of(answer) : throwError(() => response));
}
