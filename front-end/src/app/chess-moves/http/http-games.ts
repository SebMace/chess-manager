import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Observable, catchError, map, of, throwError } from 'rxjs';
import {
  BoardMove, CommentedMove, Commenting, Entry, EvaluatedPosition, Game, GameAlreadyOver, PlayersAlreadySet, GameResult, GameToKeep, Games, JudgedMove, Kept, KeptGame, MoveJudgement, PositionEvaluation, Promotion, Proposal, ProposedVariations, Replay, VariationStep,
} from '../ports/games';

@Injectable()
export class HttpGames implements Games {
  private readonly http = inject(HttpClient);

  enter(moves: string[], move: BoardMove): Observable<Entry> {
    return this.entry('api/games/moves', { moves, ...move });
  }

  enterTo(moves: string[], to: string, promotion: Promotion): Observable<Entry> {
    return this.entry('api/games/moves/to', { moves, to, promotion });
  }

  keep(game: GameToKeep): Observable<Kept> {
    return this.http.post<Kept>('api/games', game);
  }

  keepAgain(id: string, game: GameToKeep): Observable<Kept> {
    return this.http.put<Kept>(`api/games/${id}`, game).pipe(
      catchError((response: HttpErrorResponse) =>
        throwError(() => {
          if (response.error?.refusal === 'game-over') return new GameAlreadyOver();
          return response.error?.refusal === 'players-set' ? new PlayersAlreadySet() : response;
        })),
    );
  }

  kept(): Observable<KeptGame[]> {
    return this.http.get<KeptGame[]>('api/games');
  }

  delete(id: string): Observable<null> {
    return this.http.delete<null>(`api/games/${id}`);
  }

  variationsOf(id: string): Observable<ProposedVariations> {
    return this.http.get<ProposedVariations>(`api/games/${id}/variations`);
  }

  propose(id: string, insteadOf: number, moves: string[]): Observable<Proposal> {
    return this.http.put<{ pgn: string }>(`api/games/${id}/variations/${insteadOf}`, { moves }).pipe(
      map(({ pgn }): Proposal => ({ kind: 'kept', pgn })),
      catchError((response: HttpErrorResponse) =>
        response.error?.refusal === 'same-as-played'
          ? of<Proposal>({ kind: 'same-as-played' })
          : throwError(() => response)),
    );
  }

  judgementsOf(id: string): Observable<JudgedMove[]> {
    return this.http.get<JudgedMove[]>(`api/games/${id}/judgements`);
  }

  judge(id: string, move: number, judgement: MoveJudgement | undefined): Observable<{ pgn: string }> {
    return this.judgeAt(`api/games/${id}/moves/${move}`, judgement);
  }

  judgeInVariation(id: string, { insteadOf, step }: VariationStep, judgement: MoveJudgement | undefined): Observable<{ pgn: string }> {
    return this.judgeAt(`api/games/${id}/variations/${insteadOf}/moves/${step}`, judgement);
  }

  private judgeAt(move: string, judgement: MoveJudgement | undefined): Observable<{ pgn: string }> {
    const url = `${move}/judgement`;
    return judgement ? this.http.put<{ pgn: string }>(url, { judgement }) : this.http.delete<{ pgn: string }>(url);
  }

  evaluationsOf(id: string): Observable<EvaluatedPosition[]> {
    return this.http.get<EvaluatedPosition[]>(`api/games/${id}/evaluations`);
  }

  evaluate(id: string, move: number, evaluation: PositionEvaluation | undefined): Observable<{ pgn: string }> {
    const url = `api/games/${id}/moves/${move}/evaluation`;
    return evaluation ? this.http.put<{ pgn: string }>(url, { evaluation }) : this.http.delete<{ pgn: string }>(url);
  }

  commentsOf(id: string): Observable<CommentedMove[]> {
    return this.http.get<CommentedMove[]>(`api/games/${id}/comments`);
  }

  comment(id: string, move: number, comment: string): Observable<Commenting> {
    return this.commentAt(`api/games/${id}/moves/${move}`, comment);
  }

  commentInVariation(id: string, { insteadOf, step }: VariationStep, comment: string): Observable<Commenting> {
    return this.commentAt(`api/games/${id}/variations/${insteadOf}/moves/${step}`, comment);
  }

  private commentAt(move: string, comment: string): Observable<Commenting> {
    const url = `${move}/comment`;
    const asked = comment.trim()
      ? this.http.put<{ pgn: string }>(url, { comment })
      : this.http.delete<{ pgn: string }>(url);
    return asked.pipe(
      map(({ pgn }): Commenting => ({ kind: 'kept', pgn })),
      catchError((response: HttpErrorResponse) =>
        response.error?.refusal === 'unwritable-comment'
          ? of<Commenting>({ kind: 'unwritable' })
          : throwError(() => response)),
    );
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
    return this.http.post<Game & { result: GameResult }>('api/games/replay', { pgn }).pipe(
      map(({ result, ...game }): Replay => ({ kind: 'replayed', game, result })),
      catchError((response: HttpErrorResponse) => {
        if (response.status !== 400) return throwError(() => response);
        const move: string | undefined = response.error?.illegalMove;
        return of<Replay>(move ? { kind: 'illegal-move', move } : { kind: 'unreadable' });
      }),
    );
  }
}
