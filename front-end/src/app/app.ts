import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatToolbarModule } from '@angular/material/toolbar';
import { Session } from './accounts/session';
import { SignIn } from './accounts/sign-in/sign-in';

@Component({
  imports: [MatButtonModule, MatToolbarModule, RouterLink, RouterLinkActive, RouterOutlet, SignIn],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {
  protected readonly session = inject(Session);
  protected readonly links = [
    { path: '/', name: 'Clubs' },
    { path: '/clubs/new', name: 'Créer un club' },
    { path: '/competitions', name: 'Compétitions' },
    { path: '/competitions/new', name: 'Créer une compétition' },
    { path: '/games/replay', name: 'Rejouer une partie' },
    { path: '/games/enter', name: 'Saisir une partie' },
    { path: '/games', name: 'Mes parties' },
  ];

  constructor() {
    this.session.load();
  }
}
