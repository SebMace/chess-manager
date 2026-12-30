import { Component, ElementRef, afterRenderEffect, inject, signal, viewChild } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { Router } from '@angular/router';
import { pgnFileName } from '../notation/pgn-file';
import { GameResult, Games, KeptGame } from '../ports/games';

const RESULTS: Record<GameResult, string> = { WHITE_WINS: '1-0', BLACK_WINS: '0-1', DRAW: '½-½', UNKNOWN: '*' };

@Component({
  selector: 'app-kept-games',
  imports: [MatButtonModule, MatCardModule],
  template: `
    <mat-card appearance="outlined" class="page-card" role="region" aria-labelledby="kept-games-title">
      <mat-card-content>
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
              @if (game.result === 'UNKNOWN') {
                <button matButton="filled" type="button" (click)="takeUp(game)">Reprendre</button>
              }
              <button matButton="tonal" type="button" (click)="consult(game)">Consulter</button>
              <button matButton="outlined" type="button" (click)="askToDelete(game)">Supprimer</button>
            </li>
          }
        </ul>
      }
      @if (toDelete(); as game) {
        <div #confirmation role="alertdialog" tabindex="-1" aria-labelledby="delete-question" class="notice">
          <p id="delete-question">Supprimer la partie {{ game.white }} – {{ game.black }} ?</p>
          <p>Si vous l'avez téléchargée, supprimez aussi {{ fileOf(game) }} dans vos Téléchargements.</p>
          <div class="actions">
            <button matButton="filled" type="button" (click)="delete(game)">Supprimer</button>
            <button matButton type="button" (click)="cancel()">Annuler</button>
          </div>
        </div>
      } @else if (notDeleted()) {
        <p role="alert" class="notice">La partie n'a pas pu être supprimée. Réessayez.</p>
      }
    </mat-card-content>
    </mat-card>
  `,
})
export class KeptGames {
  private readonly source = inject(Games);
  private readonly router = inject(Router);
  protected readonly games = signal<KeptGame[] | 'failed' | undefined>(undefined);
  protected readonly toDelete = signal<KeptGame | undefined>(undefined);
  protected readonly notDeleted = signal(false);
  protected readonly results = RESULTS;
  private readonly confirmation = viewChild<ElementRef<HTMLElement>>('confirmation');

  constructor() {
    // The confirmation follows the list: without the focus, a long list leaves it out of sight.
    // Each new question takes the focus, even while an earlier one is still open.
    afterRenderEffect(() => {
      this.toDelete();
      this.confirmation()?.nativeElement.focus();
    });
    this.source.kept().subscribe({
      next: (games) => this.games.set(games),
      error: () => this.games.set('failed'),
    });
  }

  protected consult(game: KeptGame): void {
    this.router.navigate(['/games/consult'], { state: { pgn: game.pgn, id: game.id } });
  }

  /** Goes on entering an unfinished game, which the screen reads again: the browser keeps what it is opened with. */
  protected takeUp({ id }: KeptGame): void {
    this.router.navigate(['/games/enter'], { state: { id } });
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
