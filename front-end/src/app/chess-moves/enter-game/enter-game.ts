import { Component, computed, inject, signal } from '@angular/core';
import { ChessBoard, Orientation, SquaresMove } from '../board/chess-board';
import { inFrench, numbered } from '../notation/notation';
import { Entry, GameResult, Games, PlayedMove, Promotion } from '../ports/games';
import { Observable } from 'rxjs';

const STARTING_POSITION = 'rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1';

type Notice = 'none' | 'illegal-move' | 'several-pieces' | 'failed';
type Keeping = 'ready' | 'keeping' | 'kept' | 'failed';

/** A player's name as part of a file name, without the spaces and the characters a file name cannot hold. */
const inFileName = (name: string) => name.trim().replace(/[\s\\/:*?"<>|]+/g, '_') || 'Inconnu';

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
      @if (writtenMoves().length) {
        <form class="keep" aria-label="Conserver la partie" (submit)="keep($event)">
          <label>Blancs <input type="text" [value]="white()" (input)="nameWhite($event)" /></label>
          <label>Noirs <input type="text" [value]="black()" (input)="nameBlack($event)" /></label>
          <label>Résultat
            <select (change)="tellResult($event)">
              @for (choice of results; track choice.result) {
                <option [value]="choice.result" [selected]="choice.result === result()">{{ choice.name }}</option>
              }
            </select>
          </label>
          <button type="submit" [disabled]="keeping() === 'keeping' || keeping() === 'kept'">Conserver la partie</button>
        </form>
      }
      @if (keeping() === 'kept') {
        <p role="status" class="success">
          La partie a été conservée.
          <a [href]="pgnFile()" [download]="pgnFileName()">Télécharger le PGN</a>
        </p>
      } @else if (keeping() === 'failed') {
        <p role="alert" class="notice">La partie n'a pas pu être conservée. Réessayez.</p>
      }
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
  protected readonly white = signal('');
  protected readonly black = signal('');
  protected readonly result = signal<GameResult>('UNKNOWN');
  protected readonly keeping = signal<Keeping>('ready');
  protected readonly pgnFileName = computed(() => `${inFileName(this.white())}_B_${inFileName(this.black())}_N.pgn`);
  private waiting = false;
  private readonly pgn = signal('');
  /** The PGN as a file the browser saves where it saves its downloads. */
  protected readonly pgnFile = computed(
    () => `data:application/x-chess-pgn;charset=utf-8,${encodeURIComponent(this.pgn())}`,
  );

  protected readonly results: { result: GameResult; name: string }[] = [
    { result: 'UNKNOWN', name: 'Inconnu' },
    { result: 'WHITE_WINS', name: '1-0' },
    { result: 'BLACK_WINS', name: '0-1' },
    { result: 'DRAW', name: '½-½' },
  ];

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
    this.keeping.set('ready');
  }

  protected startOver(): void {
    this.forgetPending();
    this.moves.set([]);
    this.white.set('');
    this.black.set('');
    this.result.set('UNKNOWN');
    this.keeping.set('ready');
  }

  protected nameWhite(event: Event): void {
    this.white.set((event.target as HTMLInputElement).value);
    this.keeping.set('ready');
  }

  protected nameBlack(event: Event): void {
    this.black.set((event.target as HTMLInputElement).value);
    this.keeping.set('ready');
  }

  protected tellResult(event: Event): void {
    this.result.set((event.target as HTMLSelectElement).value as GameResult);
    this.keeping.set('ready');
  }

  protected keep(event: Event): void {
    event.preventDefault();
    this.keeping.set('keeping');
    const game = { moves: this.sans(), white: this.white(), black: this.black(), result: this.result() };
    // An answer that comes after the game has changed says nothing of the game on screen.
    const stillShown = () => this.keeping() === 'keeping';
    this.games.keep(game).subscribe({
      next: (pgn) => {
        if (!stillShown()) return;
        this.pgn.set(pgn);
        this.keeping.set('kept');
      },
      error: () => stillShown() && this.keeping.set('failed'),
    });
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
        if (entry.kind === 'entered') {
          this.moves.set(entry.game.moves);
          this.keeping.set('ready');
        } else if (entry.kind === 'promotion-required') this.promoting.set(ask);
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
