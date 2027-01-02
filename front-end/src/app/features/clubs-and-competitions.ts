import { Injectable, inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Observable, catchError, map, of, shareReplay } from 'rxjs';
import { Features } from './ports/features';

/** Whether this installation opens clubs and competitions, asked once. Without an answer, they stay closed. */
@Injectable({ providedIn: 'root' })
export class ClubsAndCompetitions {
  readonly open: Observable<boolean> = inject(Features)
    .clubsAndCompetitions()
    .pipe(catchError(() => of(false)), shareReplay(1));
}

/** Where they are closed, their addresses lead to the games. */
export const clubsAndCompetitionsOpen: CanActivateFn = () => {
  const router = inject(Router);
  return inject(ClubsAndCompetitions).open.pipe(map((open) => open || router.parseUrl('/games')));
};
