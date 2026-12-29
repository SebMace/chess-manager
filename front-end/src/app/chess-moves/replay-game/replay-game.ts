import { Component, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { Location, NgTemplateOutlet } from '@angular/common';
import { ChessBoard, Orientation } from '../board/chess-board';
import { inFrench, numbered } from '../notation/notation';
import { pgnFile, pgnFileNameOf } from '../notation/pgn-file';
import { DownloadHelp } from '../download-help/download-help';
import { GameNavigation } from '../navigation/game-navigation';
import { MoveList } from '../move-list/move-list';
import { GameResult, Games, Replay } from '../ports/games';

const FINAL_SCORES: Record<GameResult, string | undefined> = {
  WHITE_WINS: '1-0 · Victoire des blancs',
  BLACK_WINS: '0-1 · Victoire des noirs',
  DRAW: '½-½ · Partie nulle',
  UNKNOWN: undefined,
};

type Outcome = Replay | { kind: 'none' } | { kind: 'empty' } | { kind: 'failed' };

@Component({
  selector: 'app-replay-game',
  imports: [NgTemplateOutlet, ChessBoard, DownloadHelp, GameNavigation, MoveList, MatButtonModule, MatCardModule, MatFormFieldModule, MatInputModule],
  template: `
    <mat-card appearance="outlined" class="page-card" role="region" aria-labelledby="replay-game-title">
      <mat-card-content>
      <h2 id="replay-game-title">Rejouer une partie</h2>
      <!-- A game is pasted above its board; a consulted one is read on its board first, its PGN after. -->
      @if (!openedWith) {
        <ng-container [ngTemplateOutlet]="pgnPanel" />
      }

      @let result = outcome();
      @if (result.kind === 'replayed') {
        <div class="game">
          <div class="board">
            <app-chess-board [position]="position()" [orientation]="orientation()" />
            <app-game-navigation [played]="played()" [last]="moves().length" (goTo)="goTo($event)" (turned)="turnAround()" />
            <p aria-live="polite">{{ caption() }}</p>
            <p class="credit">
              Pièces : <a href="https://commons.wikimedia.org/wiki/Category:SVG_chess_pieces/Standard">Wikimedia Commons</a>,
              CC BY-SA 3.0
            </p>
          </div>
          <app-move-list [moves]="moves()" [current]="played()" [score]="finalScore()" (goTo)="goTo($event)" />
        </div>
      } @else if (result.kind === 'empty') {
        <p role="alert" class="notice">Collez une partie avant de la rejouer.</p>
      } @else if (result.kind === 'illegal-move') {
        <p role="alert" class="notice">Le coup {{ result.move }} est illégal.</p>
      } @else if (result.kind === 'unreadable') {
        <p role="alert" class="notice">Ce texte n'est pas lisible comme une partie.</p>
      } @else if (result.kind === 'failed') {
        <p role="alert" class="notice">La partie n'a pas pu être rejouée. Réessayez.</p>
      }

      @if (openedWith) {
        <ng-container [ngTemplateOutlet]="pgnPanel" />
      }
    </mat-card-content>
    </mat-card>

    <ng-template #pgnPanel>
      <form novalidate (submit)="replay($event, pgn.value)">
        <div class="pgn-field">
          <mat-form-field appearance="outline">
            <mat-label>{{ openedWith ? 'PGN' : 'Collez la partie (PGN)' }}</mat-label>
            <textarea matInput id="pgn" #pgn rows="4" [value]="openedWith" [readonly]="!!openedWith"
              placeholder="1. e4 e5 2. Nf3 Nc6 *"></textarea>
          </mat-form-field>
          @if (outcome().kind === 'replayed') {
            <button matButton type="button" class="copy" aria-label="Copier le PGN" title="Copier le PGN" (click)="copy()">
              ⧉ Copier
            </button>
          }
        </div>
        @if (!openedWith) {
          <button matButton="filled" type="submit">Rejouer</button>
        }
      </form>
      @if (outcome().kind === 'replayed') {
        <div class="save">
          <a matButton="outlined" [href]="file()" [download]="fileName()">Télécharger le PGN</a>
          <app-download-help />
          <span role="status">{{ copied() === 'done' ? 'PGN copié dans le presse-papiers.' : '' }}</span>
        </div>
        @if (copied() === 'failed') {
          <p role="alert" class="notice">Le PGN n'a pas pu être copié. Réessayez.</p>
        }
      }
    </ng-template>
  `,
})
export class ReplayGame {
  private readonly games = inject(Games);
  protected readonly outcome = signal<Outcome>({ kind: 'none' });
  protected readonly played = signal(0);
  /** The PGN of the game on screen, which the text area may no longer hold. */
  private readonly shown = signal('');
  protected readonly file = computed(() => pgnFile(this.shown()));
  protected readonly fileName = computed(() => pgnFileNameOf(this.shown()));
  protected readonly copied = signal<'no' | 'done' | 'failed'>('no');
  protected readonly orientation = signal<Orientation>('white');

  /** The PGN of the kept game the player chose to consult, if the screen was opened from the list. */
  protected readonly openedWith = (inject(Location).getState() as { pgn?: string } | null)?.pgn ?? '';

  constructor() {
    if (this.openedWith) this.show(this.openedWith);
  }

  private readonly game = computed(() => {
    const result = this.outcome();
    return result.kind === 'replayed' ? result.game : undefined;
  });

  protected readonly finalScore = computed(() => {
    const result = this.outcome();
    return result.kind === 'replayed' ? FINAL_SCORES[result.result] : undefined;
  });

  private readonly positions = computed(() => {
    const game = this.game();
    return game ? [game.startingPosition, ...game.moves.map((move) => move.position)] : [];
  });

  protected readonly position = computed(() => this.positions()[this.played()]);

  protected readonly moves = computed(() =>
    (this.game()?.moves ?? []).map((move, index) => {
      const written = numbered(this.positions()[index], inFrench(move.san));
      return { number: written.split(' ')[0], san: inFrench(move.san), written };
    }),
  );

  protected readonly caption = computed(() =>
    this.played() === 0 ? 'Position de départ' : `Après ${this.moves()[this.played() - 1].written}`,
  );

  protected replay(event: Event, pgn: string): void {
    event.preventDefault();
    if (!pgn.trim()) {
      this.outcome.set({ kind: 'empty' });
      return;
    }
    this.show(pgn);
  }

  private show(pgn: string): void {
    this.games.replay(pgn).subscribe({
      next: (replay) => {
        this.played.set(0);
        this.shown.set(pgn);
        this.copied.set('no');
        this.outcome.set(replay);
      },
      error: () => this.outcome.set({ kind: 'failed' }),
    });
  }

  protected copy(): void {
    navigator.clipboard.writeText(this.shown()).then(
      () => this.copied.set('done'),
      () => this.copied.set('failed'),
    );
  }

  protected goTo(played: number): void {
    this.played.set(Math.max(0, Math.min(this.moves().length, played)));
  }

  protected turnAround(): void {
    this.orientation.update((side) => (side === 'white' ? 'black' : 'white'));
  }
}
