import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Observable, catchError, throwError } from 'rxjs';
import { FfeIdAlreadyKnown, Member, Members } from '../ports/members';

@Injectable()
export class HttpMembers implements Members {
  private readonly http = inject(HttpClient);

  ofClub(clubId: string): Observable<Member[]> {
    return this.http.get<Member[]>(`api/clubs/${clubId}/members`);
  }

  register(clubId: string, member: Member): Observable<void> {
    return this.http.post<void>(`api/clubs/${clubId}/members`, member).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => (error.status === 409 ? new FfeIdAlreadyKnown(member.ffeId) : error))),
    );
  }
}
