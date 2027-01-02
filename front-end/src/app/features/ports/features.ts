import { Observable } from 'rxjs';

/** What this installation offers, as the back-end says. */
export abstract class Features {
  abstract clubsAndCompetitions(): Observable<boolean>;
}
