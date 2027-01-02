import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Observable, catchError, map, of, throwError } from 'rxjs';
import { Sessions, SignInAnswer } from '../ports/sessions';

@Injectable()
export class HttpSessions implements Sessions {
  private readonly http = inject(HttpClient);

  current(): Observable<string | null> {
    return this.http.get<{ username: string }>('api/session').pipe(
      map((session) => session.username),
      answeredBy<string | null>({ 401: null }),
    );
  }

  signIn(username: string, password: string): Observable<SignInAnswer> {
    return this.http.post('api/login', new HttpParams({ fromObject: { username, password } })).pipe(
      map((): SignInAnswer => 'accepted'),
      answeredBy<SignInAnswer>({ 401: 'refused', 429: 'too-many' }),
    );
  }

  signOut(): Observable<null> {
    return this.http.post<null>('api/logout', null);
  }
}

/** Some refusals are answers of the back-end, not failures. */
function answeredBy<T>(answers: Record<number, T>) {
  return catchError<T, Observable<T>>((response: HttpErrorResponse) =>
    response.status in answers ? of(answers[response.status]) : throwError(() => response));
}
