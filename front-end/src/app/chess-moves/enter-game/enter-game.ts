import { Component, computed, inject, signal } from '@angular/core';
import { ChessBoard, Orientation, SquaresMove } from '../board/chess-board';
import { inFrench, numbered } from '../notation/notation';
import { Entry, Games, PlayedMove, Promotion } from '../ports/games';
import { Observable } from 'rxjs';

const STARTING_POSITION = 'rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1';

type Notice = 'none' | 'illegal-move' | 'several-pieces' | 'failed';

@Component({
  selector: 'app-enter-game',
  imports: [ChessBoard],
  styleUrl: '../replay-game/replay-game.css',
  template: `
    <section class="card" aria-labelledby="enter-game-title">
      <h2 id="enter-game-title">Saisir une partie</h2>
      <p>Jouez un coup : glissez une pièce, ou cliquez sa case de départ puis sa case d'arrivée. Si une seule pièce peut
        aller sur une case, cliquez simplement cette case.</p>
      <div class="game">
        <div class="board">
          <app-chess-board
            [position]="position()"
            [orientation]="orientation()"
            [movable]="!promoting()"
            [redraw]="redraw()"
            (moved)="play($event)"
            (chosen)="playTo($event)"
          />
          @if (promoting()) {
            <div class="controls" role="group" aria-label="Choisissez la pièce de la promotion">
              @for (piece of pieces; track piece.promotion) {
                <button type="button" (click)="promote(piece.promotion)">{{ piece.name }}</button>
              }
            </div>
          }
          <div class="controls">
            <button type="button" (click)="takeBack()">Annuler le dernier coup</button>
            <button type="button" (click)="startOver()">Recommencer</button>
            <button type="button" (click)="turnAround()">Retourner</button>
          </div>
          <p aria-live="polite">{{ sideToMove() }}</p>
          <p class="credit">
            Pièces : <a href="https://commons.wikimedia.org/wiki/Category:SVG_chess_pieces/Standard">Wikimedia Commons</a>,
            CC BY-SA 3.0
          </p>
        </div>
        <ol class="moves" aria-label="Coups">
          @for (move of writtenMoves(); track $index) {
            <li>
              <span class="number">{{ move.number }}</span>
              <span>{{ move.san }}</span>
            </li>
          }
        </ol>
      </div>
      @if (notice() === 'illegal-move') {
        <p role="alert" class="notice">Ce coup est illégal.</p>
      } @else if (notice() === 'several-pieces') {
        <p role="alert" class="notice">Plusieurs pièces peuvent aller sur cette case : choisissez la pièce.</p>
      } @else if (notice() === 'failed') {
        <p role="alert" class="notice">Le coup n'a pas pu être joué. Réessayez.</p>
      }
    </section>
  `,
})
export class EnterGame {
  private readonly games = inject(Games);
  protected readonly orientation = signal<Orientation>('white');
  protected readonly notice = signal<Notice>('none');
  /** How to play the move of a pawn once the player has chosen the piece it becomes. */
  protected readonly promoting = signal<((promotion: Promotion) => Observable<Entry>) | undefined>(undefined);
  protected readonly redraw = signal(0);
  private readonly moves = signal<PlayedMove[]>([]);
  private waiting = false;

  protected readonly pieces: { promotion: Promotion; name: string }[] = [
    { promotion: 'QUEEN', name: 'Dame' },
    { promotion: 'ROOK', name: 'Tour' },
    { promotion: 'BISHOP', name: 'Fou' },
    { promotion: 'KNIGHT', name: 'Cavalier' },
  ];

  protected readonly position = computed(() => this.moves().at(-1)?.position ?? STARTING_POSITION);

  protected readonly sideToMove = computed(() =>
    this.moves().length % 2 === 0 ? 'Aux blancs de jouer' : 'Aux noirs de jouer',
  );

  protected readonly writtenMoves = computed(() =>
    this.moves().map((move, index) => {
      const before = this.moves()[index - 1]?.position ?? STARTING_POSITION;
      const [number, san] = numbered(before, inFrench(move.san)).split(' ');
      return { number, san };
    }),
  );

  protected play(move: SquaresMove): void {
    this.enter((promotion) => this.games.enter(this.sans(), { ...move, promotion }));
  }

  protected playTo(square: string): void {
    this.enter((promotion) => this.games.enterTo(this.sans(), square, promotion));
  }

  protected promote(promotion: Promotion): void {
    this.enter(this.promoting()!, promotion);
  }

  protected takeBack(): void {
    this.forgetPending();
    this.moves.update((moves) => moves.slice(0, -1));
  }

  protected startOver(): void {
    this.forgetPending();
    this.moves.set([]);
  }

  protected turnAround(): void {
    this.orientation.update((side) => (side === 'white' ? 'black' : 'white'));
  }

  private sans(): string[] {
    return this.moves().map((played) => played.san);
  }

  private forgetPending(): void {
    this.notice.set('none');
    this.promoting.set(undefined);
    // A piece may stand where the player put it without the game holding that move.
    this.redraw.update((times) => times + 1);
  }

  private enter(ask: (promotion: Promotion) => Observable<Entry>, promotion: Promotion = 'NONE'): void {
    // One move at a time: a second one would be written after a game that does not hold the first yet.
    if (this.waiting) return;
    this.waiting = true;
    this.notice.set('none');
    this.promoting.set(undefined);
    ask(promotion).subscribe({
      next: (entry) => {
        this.waiting = false;
        if (entry.kind === 'entered') this.moves.set(entry.game.moves);
        else if (entry.kind === 'promotion-required') this.promoting.set(ask);
        else this.refuse(entry.kind === 'no-piece' ? 'none' : entry.kind);
      },
      error: () => {
        this.waiting = false;
        this.refuse('failed');
      },
    });
  }

  private refuse(notice: Notice): void {
    this.notice.set(notice);
    this.redraw.update((times) => times + 1);
  }
}
