import { Observable } from 'rxjs';

export type SignInAnswer = 'accepted' | 'refused' | 'too-many';

/** Who is signed in, as the back-end knows it. */
export abstract class Sessions {
  /** The username of the person signed in, or null when nobody is. */
  abstract current(): Observable<string | null>;

  /** 'too-many' when too many attempts have failed: none is looked at for a while. */
  abstract signIn(username: string, password: string): Observable<SignInAnswer>;

  abstract signOut(): Observable<null>;
}
