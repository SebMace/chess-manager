import { Injectable, inject, signal } from '@angular/core';
import { Sessions } from './ports/sessions';

/** Who is signed in on this screen: undefined until the back-end has said, null when nobody is. */
@Injectable({ providedIn: 'root' })
export class Session {
  private readonly sessions = inject(Sessions);
  readonly username = signal<string | null | undefined>(undefined);

  load(): void {
    this.sessions.current().subscribe({
      next: (username) => this.username.set(username),
      // Without an answer, the sign-in screen is where the failure can be said and tried again.
      error: () => this.username.set(null),
    });
  }

  signOut(): void {
    this.sessions.signOut().subscribe(() => this.ended());
  }

  ended(): void {
    this.username.set(null);
  }
}
