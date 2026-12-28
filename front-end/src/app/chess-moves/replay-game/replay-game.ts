import { Component, computed, inject, signal } from '@angular/core';
import { Location } from '@angular/common';
import { ChessBoard, Orientation } from '../board/chess-board';
import { inFrench, numbered } from '../notation/notation';
import { pgnFile, pgnFileNameOf } from '../notation/pgn-file';
import { DownloadHelp } from '../download-help/download-help';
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
  imports: [ChessBoard, DownloadHelp],
  styleUrl: './replay-game.css',
  template: `
    <section class="card" aria-labelledby="replay-game-title">
      <h2 id="replay-game-title">Rejouer une partie</h2>
      <form novalidate (submit)="replay($event, pgn.value)">
        <label for="pgn">{{ openedWith ? 'PGN' : 'Collez la partie (PGN)' }}</label>
        <div class="pgn-field">
          <textarea
            id="pgn"
            #pgn
            rows="4"
            [value]="openedWith"
            [readOnly]="!!openedWith"
            placeholder="1. e4 e5 2. Nf3 Nc6 *"
          ></textarea>
          @if (outcome().kind === 'replayed') {
            <button type="button" class="copy" aria-label="Copier le PGN" title="Copier le PGN" (click)="copy()">
              ⧉ Copier
            </button>
          }
        </div>
        @if (!openedWith) {
          <button type="submit">Rejouer</button>
        }
      </form>

      @let result = outcome();
      @if (result.kind === 'replayed') {
        <div class="save">
          <a [href]="file()" [download]="fileName()">Télécharger le PGN</a>
          <app-download-help />
          <span role="status">{{ copied() === 'done' ? 'PGN copié dans le presse-papiers.' : '' }}</span>
        </div>
        @if (copied() === 'failed') {
          <p role="alert" class="notice">Le PGN n'a pas pu être copié. Réessayez.</p>
        }
        <div class="game">
          <div class="board">
            <app-chess-board [position]="position()" [orientation]="orientation()" />
            <div class="controls">
              <button type="button" aria-label="Début" (click)="goTo(0)">⏮</button>
              <button type="button" aria-label="Coup précédent" (click)="goTo(played() - 1)">◀</button>
              <button type="button" aria-label="Coup suivant" (click)="goTo(played() + 1)">▶</button>
              <button type="button" aria-label="Fin" (click)="goTo(moves().length)">⏭</button>
              <button type="button" (click)="turnAround()">Retourner</button>
            </div>
            <p aria-live="polite">{{ caption() }}</p>
            <p class="credit">
              Pièces : <a href="https://commons.wikimedia.org/wiki/Category:SVG_chess_pieces/Standard">Wikimedia Commons</a>,
              CC BY-SA 3.0
            </p>
          </div>
          <ol class="moves" aria-label="Coups">
            @for (move of moves(); track $index) {
              <li>
                <span class="number">{{ move.number }}</span>
                <button type="button" [attr.aria-pressed]="played() === $index + 1" (click)="goTo($index + 1)">{{ move.san }}</button>
              </li>
            }
            @if (finalScore(); as score) {
              <li class="score">{{ score }}</li>
            }
          </ol>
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
    </section>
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
