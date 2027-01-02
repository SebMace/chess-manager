import { Observable } from 'rxjs';

/** A person interested in a club who has no license, as the administrator provides them and is shown them. */
export interface Prospect {
  firstName: string;
  lastName: string;
  /** Null when the person gave none. */
  email: string | null;
}

/** Port: the prospects of a club. */
export abstract class Prospects {
  abstract ofClub(clubId: string): Observable<Prospect[]>;
  abstract register(clubId: string, prospect: Prospect): Observable<void>;
}
