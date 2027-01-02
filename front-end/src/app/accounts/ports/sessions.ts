import { Observable } from 'rxjs';

/** Who is signed in, as the back-end knows it. */
export abstract class Sessions {
  /** The username of the person signed in, or null when nobody is. */
  abstract current(): Observable<string | null>;

  /** False when the username or the password is refused. */
  abstract signIn(username: string, password: string): Observable<boolean>;

  abstract signOut(): Observable<null>;
}
