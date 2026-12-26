import { Component, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { pgnFileName } from '../notation/pgn-file';
import { GameResult, Games, KeptGame } from '../ports/games';

const RESULTS: Record<GameResult, string> = { WHITE_WINS: '1-0', BLACK_WINS: '0-1', DRAW: '½-½', UNKNOWN: '*' };

@Component({
  selector: 'app-kept-games',
  styleUrl: '../replay-game/replay-game.css',
  template: `
    <section class="card" aria-labelledby="kept-games-title">
      <h2 id="kept-games-title">Parties enregistrées</h2>
      @let list = games();
      @if (list === 'failed') {
        <p role="alert" class="notice">Les parties n'ont pas pu être lues. Réessayez.</p>
      } @else if (list && !list.length) {
        <p>Aucune partie enregistrée.</p>
      } @else if (list) {
        <ul class="kept">
          @for (game of list; track game.id) {
            <li>
              <span class="players">{{ game.white }} – {{ game.black }} <span class="number">{{ results[game.result] }}</span></span>
              <button type="button" (click)="consult(game)">Consulter</button>
              <button type="button" (click)="askToDelete(game)">Supprimer</button>
            </li>
          }
        </ul>
      }
      @if (toDelete(); as game) {
        <div role="alertdialog" aria-labelledby="delete-question" class="notice">
          <p id="delete-question">Supprimer la partie {{ game.white }} – {{ game.black }} ?</p>
          <p>Si vous l'avez téléchargée, supprimez aussi {{ fileOf(game) }} dans vos Téléchargements.</p>
          <div class="confirm">
            <button type="button" class="danger" (click)="delete(game)">Supprimer</button>
            <button type="button" (click)="cancel()">Annuler</button>
          </div>
        </div>
      } @else if (notDeleted()) {
        <p role="alert" class="notice">La partie n'a pas pu être supprimée. Réessayez.</p>
      }
    </section>
  `,
})
export class KeptGames {
  private readonly source = inject(Games);
  private readonly router = inject(Router);
  protected readonly games = signal<KeptGame[] | 'failed' | undefined>(undefined);
  protected readonly toDelete = signal<KeptGame | undefined>(undefined);
  protected readonly notDeleted = signal(false);
  protected readonly results = RESULTS;

  constructor() {
    this.source.kept().subscribe({
      next: (games) => this.games.set(games),
      error: () => this.games.set('failed'),
    });
  }

  protected consult(game: KeptGame): void {
    this.router.navigate(['/games/replay'], { state: { pgn: game.pgn } });
  }

  protected askToDelete(game: KeptGame): void {
    this.notDeleted.set(false);
    this.toDelete.set(game);
  }

  protected cancel(): void {
    this.toDelete.set(undefined);
  }

  protected delete(game: KeptGame): void {
    this.toDelete.set(undefined);
    this.source.delete(game.id).subscribe({
      next: () => this.games.update((games) => (games as KeptGame[]).filter((kept) => kept.id !== game.id)),
      error: () => this.notDeleted.set(true),
    });
  }

  protected fileOf(game: KeptGame): string {
    return pgnFileName(game.white, game.black);
  }
}
