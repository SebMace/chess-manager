import { Component, computed, inject, signal } from '@angular/core';
import { ChessBoard, Orientation } from '../board/chess-board';
import { Games, Replay } from '../ports/games';

type Outcome = Replay | { kind: 'none' } | { kind: 'empty' } | { kind: 'failed' };

/** The French initials of the pieces: Roi, Dame, Tour, Fou, Cavalier. */
const FRENCH_PIECES: Record<string, string> = { K: 'R', Q: 'D', R: 'T', B: 'F', N: 'C' };

const inFrench = (san: string) => san.replace(/[KQRBN]/g, (piece) => FRENCH_PIECES[piece]);

/** The move as a score sheet numbers it from the position it was played from. */
const numbered = (positionBefore: string, san: string) => {
  const [, side, , , , moveNumber] = positionBefore.split(' ');
  return `${moveNumber}${side === 'b' ? '...' : '.'} ${san}`;
};

@Component({
  selector: 'app-replay-game',
  imports: [ChessBoard],
  styleUrl: './replay-game.css',
  template: `
    <section class="card" aria-labelledby="replay-game-title">
      <h2 id="replay-game-title">Rejouer une partie</h2>
      <form novalidate (submit)="replay($event, pgn.value)">
        <label for="pgn">Collez la partie (PGN)</label>
        <textarea id="pgn" #pgn rows="4" placeholder="1. e4 e5 2. Nf3 Nc6 *"></textarea>
        <button type="submit">Rejouer</button>
      </form>

      @let result = outcome();
      @if (result.kind === 'replayed') {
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
  protected readonly orientation = signal<Orientation>('white');

  private readonly game = computed(() => {
    const result = this.outcome();
    return result.kind === 'replayed' ? result.game : undefined;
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
    this.games.replay(pgn).subscribe({
      next: (replay) => {
        this.played.set(0);
        this.outcome.set(replay);
      },
      error: () => this.outcome.set({ kind: 'failed' }),
    });
  }

  protected goTo(played: number): void {
    this.played.set(Math.max(0, Math.min(this.moves().length, played)));
  }

  protected turnAround(): void {
    this.orientation.update((side) => (side === 'white' ? 'black' : 'white'));
  }
}
