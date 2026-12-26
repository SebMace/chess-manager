import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Observable, catchError, map, of, throwError } from 'rxjs';
import { Game, Games, Replay } from '../ports/games';

@Injectable()
export class HttpGames implements Games {
  private readonly http = inject(HttpClient);

  replay(pgn: string): Observable<Replay> {
    return this.http.post<Game>('/api/games/replay', { pgn }).pipe(
      map((game): Replay => ({ kind: 'replayed', game })),
      catchError((response: HttpErrorResponse) => {
        if (response.status !== 400) return throwError(() => response);
        const move: string | undefined = response.error?.illegalMove;
        return of<Replay>(move ? { kind: 'illegal-move', move } : { kind: 'unreadable' });
      }),
    );
  }
}
