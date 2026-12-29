import { Component, computed, inject, linkedSignal, signal } from '@angular/core';
import { Location } from '@angular/common';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { ChessBoard, Orientation, SquaresMove } from '../board/chess-board';
import { inFrench, numbered } from '../notation/notation';
import { pgnFile, pgnFileName as fileNameOf } from '../notation/pgn-file';
import { DownloadHelp } from '../download-help/download-help';
import { GameNavigation } from '../navigation/game-navigation';
import { MoveList } from '../move-list/move-list';
import { Entry, GameResult, Games, PlayedMove, Promotion } from '../ports/games';
import { Observable } from 'rxjs';

const STARTING_POSITION = 'rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1';

type Notice = 'none' | 'illegal-move' | 'several-pieces' | 'failed';
type Keeping = 'ready' | 'keeping' | 'saved' | 'kept' | 'failed';

@Component({
  selector: 'app-enter-game',
  imports: [ChessBoard, DownloadHelp, GameNavigation, MoveList, MatButtonModule, MatCardModule, MatFormFieldModule, MatInputModule],
  template: `
    <mat-card appearance="outlined" class="page-card" role="region" aria-labelledby="enter-game-title">
      <mat-card-content>
      <h2 id="enter-game-title">Saisir une partie</h2>
      <p>Jouez un coup : glissez une pièce, ou cliquez sa case de départ puis sa case d'arrivée. Si une seule pièce peut
        aller sur une case, cliquez simplement cette case.</p>
      <div class="game">
        <div class="board">
          <app-chess-board
            [position]="position()"
            [orientation]="orientation()"
            [movable]="!promoting() && !frozen() && (!over() || shown() < moves().length)"
            [redraw]="redraw()"
            (moved)="play($event)"
            (chosen)="playTo($event)"
          />
          @if (promoting()) {
            <div class="controls" role="group" aria-label="Choisissez la pièce de la promotion">
              @for (piece of pieces; track piece.promotion) {
                <button matButton="tonal" type="button" (click)="promote(piece.promotion)">{{ piece.name }}</button>
              }
            </div>
          }
          <app-game-navigation [played]="shown()" [last]="moves().length" (goTo)="goTo($event)" (turned)="turnAround()" />
          <div class="controls">
            <button matButton="outlined" type="button" (click)="startOver()">Nouvelle partie</button>
            @if (writtenMoves().length && !over()) {
              <button matButton="outlined" type="button" [disabled]="frozen()" (click)="saveProvisionally()">
                Sauvegarde provisoire
              </button>
              <button matButton="filled" type="button" (click)="endGame()">Fin de partie</button>
            }
          </div>
          <p aria-live="polite">{{ sideToMove() }}</p>
          <p class="credit">
            Pièces : <a href="https://commons.wikimedia.org/wiki/Category:SVG_chess_pieces/Standard">Wikimedia Commons</a>,
            CC BY-SA 3.0
          </p>
        </div>
        <app-move-list [moves]="writtenMoves()" [current]="shown()" (goTo)="goTo($event)" />
      </div>
      @if (writtenMoves().length) {
        <form class="keep" aria-label="Conserver la partie" (submit)="keep($event)">
          <div class="fields">
          <mat-form-field appearance="outline">
            <mat-label>Blancs</mat-label>
            <input matInput type="text" [disabled]="frozen()" [value]="white()" (input)="nameWhite($event)" />
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>Noirs</mat-label>
            <input matInput type="text" [disabled]="frozen()" [value]="black()" (input)="nameBlack($event)" />
          </mat-form-field>
          @if (over()) {
          <mat-form-field appearance="outline">
            <mat-label>Résultat</mat-label>
            <select matNativeControl [disabled]="frozen() || !!checkmate()" (change)="tellResult($event)">
              <option value="" disabled [selected]="!result()">Choisir…</option>
              @for (choice of results; track choice.result) {
                <option [value]="choice.result" [selected]="choice.result === result()">{{ choice.name }}</option>
              }
            </select>
          </mat-form-field>
          }
          </div>
          @if (over()) {
            <div class="actions">
              <button matButton="filled" type="submit" [disabled]="frozen() || !result()">Conserver la partie</button>
            </div>
          }
        </form>
      }
      @if (notTakenUp()) {
        <p role="alert" class="notice">La partie n'a pas pu être reprise. Réessayez depuis « Mes parties ».</p>
      }
      @if (keeping() === 'saved') {
        <p role="status" class="success">
          La partie est sauvegardée provisoirement. Vous la retrouverez dans « Mes parties ».
        </p>
      } @else if (keeping() === 'kept') {
        <p role="status" class="success">
          La partie a été conservée.
          <a matButton [href]="pgnFile()" [download]="pgnFileName()">Télécharger le PGN</a>
          <app-download-help />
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
    </mat-card-content>
    </mat-card>
  `,
})
export class EnterGame {
  private readonly games = inject(Games);
  protected readonly orientation = signal<Orientation>('white');
  protected readonly notice = signal<Notice>('none');
  /** How to play the move of a pawn once the player has chosen the piece it becomes. */
  protected readonly promoting = signal<((promotion: Promotion) => Observable<Entry>) | undefined>(undefined);
  protected readonly redraw = signal(0);
  protected readonly moves = signal<PlayedMove[]>([]);
  /** How many moves are on the board: all of them, until the player goes back through the game. */
  protected readonly shown = linkedSignal({ source: this.moves, computation: (moves) => moves.length });
  protected readonly white = signal('');
  protected readonly black = signal('');
  /** The result the player chooses, when the board does not give it. */
  private readonly toldResult = signal<GameResult | undefined>(undefined);
  protected readonly keeping = signal<Keeping>('ready');
  /** The identity of the game on screen once it has been kept, even provisionally. */
  private keptId?: string;
  /** A saved game is being read back before its entry goes on. */
  private readonly takingUp = signal(false);
  protected readonly notTakenUp = signal(false);
  /** A game being kept, or kept, is no longer entered: only a new game gives the entry back. */
  protected readonly frozen = computed(
    () => this.takingUp() || this.keeping() === 'keeping' || this.keeping() === 'kept',
  );
  protected readonly pgnFileName = computed(() => fileNameOf(this.white(), this.black()));
  private waiting = false;
  private readonly pgn = signal('');
  protected readonly pgnFile = computed(() => pgnFile(this.pgn()));

  protected readonly results: { result: GameResult; name: string }[] = [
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

  protected readonly position = computed(() => this.moves()[this.shown() - 1]?.position ?? STARTING_POSITION);

  /** The winner of a game ended by checkmate, which the notation of its last move marks with #. */
  protected readonly checkmate = computed<GameResult | undefined>(() => {
    if (!this.moves().at(-1)?.san.endsWith('#')) return undefined;
    return this.moves().length % 2 === 1 ? 'WHITE_WINS' : 'BLACK_WINS';
  });

  /** The players stopped the game without a checkmate: a resignation or an agreed draw. */
  private readonly ended = signal(false);
  protected readonly over = computed(() => this.ended() || !!this.checkmate());
  protected readonly result = computed(() => this.checkmate() ?? this.toldResult());

  protected readonly sideToMove = computed(() => {
    const winner = this.checkmate();
    if (winner) return `Échec et mat : les ${winner === 'WHITE_WINS' ? 'blancs' : 'noirs'} gagnent.`;
    if (this.ended()) return 'Partie terminée.';
    return this.shown() % 2 === 0 ? 'Aux blancs de jouer' : 'Aux noirs de jouer';
  });

  protected readonly writtenMoves = computed(() =>
    this.moves().map((move, index) => {
      const before = this.moves()[index - 1]?.position ?? STARTING_POSITION;
      const [number, san] = numbered(before, inFrench(move.san)).split(' ');
      return { number, san };
    }),
  );

  constructor() {
    const saved = inject(Location).getState() as { id?: string; pgn?: string; white?: string; black?: string } | null;
    if (saved?.id && saved.pgn) this.takeUp(saved.id, saved.pgn, saved.white ?? '', saved.black ?? '');
  }

  protected play(move: SquaresMove): void {
    this.enter((promotion) => this.games.enter(this.sansShown(), { ...move, promotion }));
  }

  protected playTo(square: string): void {
    this.enter((promotion) => this.games.enterTo(this.sansShown(), square, promotion));
  }

  protected promote(promotion: Promotion): void {
    this.enter(this.promoting()!, promotion);
  }

  protected endGame(): void {
    this.forgetPending();
    this.shown.set(this.moves().length);
    this.ended.set(true);
  }

  protected startOver(): void {
    this.forgetPending();
    this.keptId = undefined;
    this.notTakenUp.set(false);
    this.ended.set(false);
    this.moves.set([]);
    this.white.set('');
    this.black.set('');
    this.toldResult.set(undefined);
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
    this.toldResult.set((event.target as HTMLSelectElement).value as GameResult);
    this.keeping.set('ready');
  }

  protected keep(event: Event): void {
    event.preventDefault();
    const result = this.result();
    if (this.over() && result) this.store(result);
  }

  /** Keeps a game still going on, to be finished later. */
  protected saveProvisionally(): void {
    this.store('UNKNOWN');
  }

  private store(result: GameResult): void {
    this.forgetPending();
    this.keeping.set('keeping');
    const game = { moves: this.sans(), white: this.white(), black: this.black(), result };
    // An answer that comes after the game has changed says nothing of the game on screen.
    const stillShown = () => this.keeping() === 'keeping';
    const request = this.keptId ? this.games.keepAgain(this.keptId, game) : this.games.keep(game);
    request.subscribe({
      next: ({ id, pgn }) => {
        if (!stillShown()) return;
        this.keptId = id;
        this.pgn.set(pgn);
        this.keeping.set(result === 'UNKNOWN' ? 'saved' : 'kept');
      },
      error: () => stillShown() && this.keeping.set('failed'),
    });
  }

  protected goTo(shown: number): void {
    this.forgetPending();
    this.shown.set(shown);
  }

  protected turnAround(): void {
    this.orientation.update((side) => (side === 'white' ? 'black' : 'white'));
  }

  private takeUp(id: string, pgn: string, white: string, black: string): void {
    const known = (name: string) => (name === '?' ? '' : name);
    this.takingUp.set(true);
    this.games.replay(pgn).subscribe({
      next: (replay) => {
        this.takingUp.set(false);
        if (replay.kind !== 'replayed') return this.notTakenUp.set(true);
        this.keptId = id;
        this.white.set(known(white));
        this.black.set(known(black));
        this.moves.set(replay.game.moves);
      },
      error: () => {
        this.takingUp.set(false);
        this.notTakenUp.set(true);
      },
    });
  }

  private sans(): string[] {
    return this.moves().map((played) => played.san);
  }

  private sansShown(): string[] {
    return this.sans().slice(0, this.shown());
  }

  /**
   * Writes down the game a move leads to: a move other than the next one replaces what followed. A move played on
   * the board resumes the entry of a game over, whose result is to be told again.
   */
  private write(game: PlayedMove[]): void {
    this.ended.set(false);
    this.toldResult.set(undefined);
    if (game.every((move, index) => move.san === this.moves()[index]?.san)) {
      this.shown.set(game.length);
      return;
    }
    this.moves.set(game);
    this.keeping.set('ready');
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
          this.write(entry.game.moves);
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
