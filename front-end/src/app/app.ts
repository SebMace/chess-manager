import { Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatToolbarModule } from '@angular/material/toolbar';
import { Session } from './accounts/session';
import { SignIn } from './accounts/sign-in/sign-in';
import { ClubsAndCompetitions } from './features/clubs-and-competitions';

const CLUB_LINKS = [
  { path: '/', name: 'Clubs' },
  { path: '/clubs/new', name: 'Créer un club' },
  { path: '/competitions', name: 'Compétitions' },
  { path: '/competitions/new', name: 'Créer une compétition' },
];

@Component({
  imports: [MatButtonModule, MatToolbarModule, RouterLink, RouterLinkActive, RouterOutlet, SignIn],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {
  protected readonly session = inject(Session);
  private readonly router = inject(Router);
  private readonly clubsOpen = toSignal(inject(ClubsAndCompetitions).open, { initialValue: false });
  protected readonly links = computed(() => [
    ...(this.clubsOpen() ? CLUB_LINKS : []),
    { path: '/games/replay', name: 'Rejouer une partie' },
    { path: '/games/enter', name: 'Saisir une partie' },
    { path: '/games', name: 'Mes parties' },
  ]);

  /** Whose screen exists: the person signed in, or the one it waits for after their session ended. */
  protected readonly screenOf = computed(() => {
    const person = this.session.username() ?? (this.keptForInterrupted() ? this.session.interrupted() : null);
    return person ? [person] : [];
  });

  constructor() {
    this.session.load();
  }

  private keptForInterrupted(): boolean {
    let route = this.router.routerState.snapshot.root;
    while (route.firstChild) route = route.firstChild;
    return !!route.data['keptWhenSessionEnds'];
  }
}
