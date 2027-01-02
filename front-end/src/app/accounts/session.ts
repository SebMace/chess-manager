import { Injectable, inject, signal } from '@angular/core';
import { Sessions } from './ports/sessions';

/** Who is signed in on this screen: undefined until the back-end has said, null when nobody is. */
@Injectable({ providedIn: 'root' })
export class Session {
  private readonly sessions = inject(Sessions);
  readonly username = signal<string | null | undefined>(undefined);
  /** Whose session ended in the middle of an action: their screen may wait for them to sign in again. */
  readonly interrupted = signal<string | null>(null);

  load(): void {
    this.sessions.current().subscribe({
      next: (username) => {
        this.username.set(username);
        this.interrupted.set(null);
      },
      // Without an answer, the sign-in screen is where the failure can be said and tried again.
      error: () => this.username.set(null),
    });
  }

  signOut(): void {
    // Loading again also brings a new CSRF token, which the next sign-in sends back.
    this.sessions.signOut().subscribe(() => {
      // Signing out is not being interrupted: nobody's screen waits.
      this.username.set(undefined);
      this.load();
    });
  }

  /** The back-end refused an action because the session is over, or the password of a person signing in. */
  ended(): void {
    const username = this.username();
    if (!username) return;
    this.interrupted.set(username);
    this.username.set(null);
  }

  /** A screen refused what it has to show is of no use: it is opened afresh after signing in. */
  endedWhileReading(): void {
    this.ended();
    this.interrupted.set(null);
  }
}
