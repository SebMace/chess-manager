import { Component, inject, input, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { Sessions } from '../ports/sessions';
import { Session } from '../session';

const PROBLEMS = {
  incomplete: "Saisissez votre nom d'utilisateur et votre mot de passe.",
  refused: "Le nom d'utilisateur ou le mot de passe est incorrect.",
  'too-many': "Trop d'essais ratés. La connexion est refusée pendant 15 minutes.",
  failed: "La connexion n'a pas abouti. Réessayez.",
};

@Component({
  selector: 'app-sign-in',
  imports: [MatButtonModule, MatCardModule, MatFormFieldModule, MatInputModule],
  template: `
    <mat-card appearance="outlined" class="page-card" role="region" aria-labelledby="sign-in-title">
      <mat-card-content>
        <h2 id="sign-in-title">Se connecter</h2>
        @if (interrupted()) {
          <p role="status" class="notice">Votre session a expiré. Reconnectez-vous pour reprendre où vous en étiez.</p>
        }
        <form novalidate (submit)="signIn($event, username.value, password.value)">
          <div class="fields">
            <mat-form-field appearance="outline" class="field field--wide required">
              <mat-label>Nom d'utilisateur</mat-label>
              <input matInput #username autocomplete="username" autocapitalize="none" spellcheck="false"
                aria-required="true" />
            </mat-form-field>
            <mat-form-field appearance="outline" class="field field--wide required">
              <mat-label>Mot de passe</mat-label>
              <input matInput #password type="password" autocomplete="current-password" aria-required="true" />
            </mat-form-field>
          </div>
          <div class="actions">
            <button matButton="filled" type="submit">Se connecter</button>
          </div>
        </form>
        @if (problem(); as message) {
          <p role="alert" class="notice notice--failure">{{ message }}</p>
        }
      </mat-card-content>
    </mat-card>
  `,
})
export class SignIn {
  private readonly sessions = inject(Sessions);
  private readonly session = inject(Session);
  /** The screen left when the session ended waits for the person. */
  readonly interrupted = input(false);
  protected readonly problem = signal('');

  protected signIn(event: Event, username: string, password: string): void {
    event.preventDefault();
    this.problem.set(username && password ? '' : PROBLEMS.incomplete);
    if (this.problem()) return;
    this.sessions.signIn(username, password).subscribe({
      next: (answer) => (answer === 'accepted' ? this.session.load() : this.problem.set(PROBLEMS[answer])),
      error: () => this.problem.set(PROBLEMS.failed),
    });
  }
}
