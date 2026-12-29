import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatToolbarModule } from '@angular/material/toolbar';

@Component({
  imports: [MatButtonModule, MatToolbarModule, RouterLink, RouterLinkActive, RouterOutlet],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {
  protected readonly links = [
    { path: '/', name: 'Clubs' },
    { path: '/clubs/new', name: 'Créer un club' },
    { path: '/competitions', name: 'Compétitions' },
    { path: '/competitions/new', name: 'Créer une compétition' },
    { path: '/games/replay', name: 'Rejouer une partie' },
    { path: '/games/enter', name: 'Saisir une partie' },
    { path: '/games', name: 'Mes parties' },
  ];
}
