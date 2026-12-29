import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Observable, catchError, map, of, throwError } from 'rxjs';
import {
  BoardMove, Entry, Game, GameResult, GameToKeep, Games, Kept, KeptGame, Promotion, Replay,
} from '../ports/games';

@Injectable()
export class HttpGames implements Games {
  private readonly http = inject(HttpClient);

  enter(moves: string[], move: BoardMove): Observable<Entry> {
    return this.entry('/api/games/moves', { moves, ...move });
  }

  enterTo(moves: string[], to: string, promotion: Promotion): Observable<Entry> {
    return this.entry('/api/games/moves/to', { moves, to, promotion });
  }

  keep(game: GameToKeep): Observable<Kept> {
    return this.http.post<Kept>('/api/games', game);
  }

  keepAgain(id: string, game: GameToKeep): Observable<Kept> {
    return this.http.put<Kept>(`/api/games/${id}`, game);
  }

  kept(): Observable<KeptGame[]> {
    return this.http.get<KeptGame[]>('/api/games');
  }

  delete(id: string): Observable<null> {
    return this.http.delete<null>(`/api/games/${id}`);
  }

  private entry(url: string, body: object): Observable<Entry> {
    return this.http.post<Game>(url, body).pipe(
      map((game): Entry => ({ kind: 'entered', game })),
      catchError((response: HttpErrorResponse) => {
        const refusal: string | undefined = response.error?.refusal;
        if (response.status !== 400 || !refusal) return throwError(() => response);
        return of({ kind: refusal } as Entry);
      }),
    );
  }

  replay(pgn: string): Observable<Replay> {
    return this.http.post<Game & { result: GameResult }>('/api/games/replay', { pgn }).pipe(
      map(({ result, ...game }): Replay => ({ kind: 'replayed', game, result })),
      catchError((response: HttpErrorResponse) => {
        if (response.status !== 400) return throwError(() => response);
        const move: string | undefined = response.error?.illegalMove;
        return of<Replay>(move ? { kind: 'illegal-move', move } : { kind: 'unreadable' });
      }),
    );
  }
}
