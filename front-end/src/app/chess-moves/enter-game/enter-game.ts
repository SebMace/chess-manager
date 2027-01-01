import {
  Component, ElementRef, Injector, afterNextRender, afterRenderEffect, computed, inject, linkedSignal, signal, untracked, viewChild,
} from '@angular/core';
import { Location } from '@angular/common';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { Subscription, map, switchMap } from 'rxjs';
import { ChessBoard, Orientation } from '../board/chess-board';
import { BoardEntry, PROMOTION_PIECES } from '../board-entry/board-entry';
import { inFrench, numbered } from '../notation/notation';
import {
  NOT_TOLD, PlayerEntry, isTold, nameOf, playerWritten, playersAround, ratingOf,
} from '../notation/players';
import { PlayerFields } from './player-fields';
import { pgnFile, pgnFileName as fileNameOf, tagOf } from '../notation/pgn-file';
import { DownloadHelp } from '../download-help/download-help';
import { GameNavigation } from '../navigation/game-navigation';
import { MoveList } from '../move-list/move-list';
import { GameAlreadyOver, PlayersAlreadySet, GameResult, Games, PlayedMove } from '../ports/games';

const STARTING_POSITION = 'rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1';

type Keeping = 'ready' | 'keeping' | 'saved' | 'kept' | 'failed' | 'already-over' | 'players-set';

const refusalOf = (error: unknown): Keeping => {
  if (error instanceof GameAlreadyOver) return 'already-over';
  return error instanceof PlayersAlreadySet ? 'players-set' : 'failed';
};

@Component({
  selector: 'app-enter-game',
  imports: [ChessBoard, DownloadHelp, GameNavigation, MoveList, PlayerFields, MatButtonModule, MatCardModule, MatFormFieldModule, MatInputModule],
  template: `
    <mat-card appearance="outlined" class="page-card" role="region" aria-labelledby="enter-game-title">
      <mat-card-content>
      <h2 id="enter-game-title" class="screen-title">{{ titles[screen()] }}</h2>
      @if (screen() === 'entry') {
      <p>Jouez un coup : glissez une pièce, ou cliquez sa case de départ puis sa case d'arrivée. Si une seule pièce peut
        aller sur une case, cliquez simplement cette case.</p>
      <div class="game">
        <div class="board">
          @if (players().above; as player) {
            <p class="player">{{ player }}</p>
          }
          <app-chess-board
            [position]="position()"
            [orientation]="orientation()"
            [movable]="!entry.promoting() && !replacement() && !erasing() && !frozen() && (!over() || shown() < moves().length)"
            [redraw]="entry.redraw()"
            (moved)="entry.play($event)"
            (chosen)="entry.playTo($event)"
          />
          @if (players().below; as player) {
            <p class="player">{{ player }}</p>
          }
          @if (entry.promoting()) {
            <div class="controls" role="group" aria-label="Choisissez la pièce de la promotion">
              @for (piece of pieces; track piece.promotion) {
                <button matButton="tonal" type="button" (click)="entry.promote(piece.promotion)">{{ piece.name }}</button>
              }
            </div>
          }
          @if (replacement()) {
            <div #confirmation role="alertdialog" tabindex="-1" aria-labelledby="replace-question" class="notice">
              <p id="replace-question">Remplacer les coups suivants ?</p>
              <p>Les variantes se feront une fois la partie terminée.</p>
              <div class="actions">
                <button matButton="filled" type="button" (click)="replace()">Remplacer</button>
                <button matButton type="button" (click)="forgetPending()">Annuler</button>
              </div>
            </div>
          }
          @if (erasing()) {
            <div #confirmation role="alertdialog" tabindex="-1" aria-labelledby="erase-question" class="notice">
              <p id="erase-question">Effacer les coups suivants ?</p>
              <div class="actions">
                <button matButton="filled" type="button" (click)="eraseFollowing()">Effacer</button>
                <button matButton type="button" (click)="giveUpErasing()">Annuler</button>
              </div>
            </div>
          }
          <app-game-navigation [played]="shown()" [last]="moves().length" (goTo)="goTo($event)" (turned)="turnAround()" />
          <div class="controls">
            <button #newGame matButton="outlined" type="button" (click)="startOver()">Nouvelle partie</button>
            @if (moves().length) {
              <button #correction matButton="outlined" type="button" [disabled]="frozen() || entry.waiting()"
                (click)="shown() < moves().length ? erasing.set(true) : takeBack()">
                {{ shown() < moves().length ? 'Effacer les coups suivants' : 'Annuler le dernier coup' }}
              </button>
            }
            @if (writtenMoves().length) {
              @if (!over()) {
                <button matButton="outlined" type="button" [disabled]="frozen() || entry.waiting()" (click)="askProvisionalSave()">
                  Sauvegarde provisoire
                </button>
              }
              <button matButton="filled" type="button" [disabled]="entry.waiting()" (click)="endGame()">Fin de partie</button>
            }
          </div>
          <p aria-live="polite">{{ sideToMove() }}</p>
          <p class="credit">
            Pièces : <a href="https://commons.wikimedia.org/wiki/Category:SVG_chess_pieces/Standard">Wikimedia Commons</a>,
            CC BY-SA 3.0
          </p>
        </div>
        <app-move-list [moves]="writtenMoves()" [current]="shown()" (goTo)="goTo($event)"
          (vary)="variationAsked.set(true)" />
      </div>
      @if (variationAsked()) {
        <p role="alert" class="notice">
          Les variantes s'ajoutent à une partie terminée et conservée : ouvrez-la depuis « Mes parties » avec
          « Consulter ».
        </p>
      }
      } @else {
        <p>{{ sideToMove() }}</p>
        <form #form class="keep" aria-label="Conserver la partie" (submit)="keep($event)">
          @if (playersSaved()) {
            <p class="player">Blancs : {{ white() }}</p>
            <p class="player">Noirs : {{ black() }}</p>
          } @else {
            <app-player-fields side="Blancs" [disabled]="frozen() || whiteSet()" [player]="whitePlayer()"
              (playerChange)="tellWhite($event)" />
            <app-player-fields side="Noirs" [disabled]="frozen() || blackSet()" [player]="blackPlayer()"
              (playerChange)="tellBlack($event)" />
            @if (screen() === 'provisional') {
              <p class="hint">Après la sauvegarde, les joueurs ne pourront plus être modifiés.</p>
            }
          }
          <div class="fields">
          @if (screen() === 'end') {
          <mat-form-field appearance="outline">
            <mat-label>Résultat</mat-label>
            <select #resultChoice matNativeControl [disabled]="frozen() || !!checkmate()" (change)="tellResult($event)">
              <option value="" disabled [selected]="!result()">Choisir…</option>
              @for (choice of results; track choice.result) {
                <option [value]="choice.result" [selected]="choice.result === result()">{{ choice.name }}</option>
              }
            </select>
          </mat-form-field>
          }
          </div>
          <div class="actions">
            <button #submit matButton="filled" type="submit" [disabled]="frozen() || entry.waiting() || !playersTold() || (screen() === 'end' && !result())">
              {{ screen() === 'end' ? 'Conserver la partie' : 'Sauvegarder' }}
            </button>
            @if (!frozen()) {
              <button matButton type="button" (click)="resume()">Revenir à la partie</button>
            }
            <button matButton="outlined" type="button" (click)="startOver()">Nouvelle partie</button>
          </div>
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
      } @else if (keeping() === 'already-over') {
        <p role="alert" class="notice">
          Cette partie est déjà terminée : elle n'a pas été modifiée. Retrouvez-la dans « Mes parties ».
        </p>
      } @else if (keeping() === 'players-set') {
        <p role="alert" class="notice">
          Les joueurs de cette partie sont déjà enregistrés : ils n'ont pas été modifiés. Reprenez-la depuis
          « Mes parties ».
        </p>
      } @else if (keeping() === 'failed') {
        <p role="alert" class="notice">La partie n'a pas pu être conservée. Réessayez.</p>
      }
      @if (entry.notice() === 'illegal-move') {
        <p role="alert" class="notice">Ce coup est illégal.</p>
      } @else if (entry.notice() === 'several-pieces') {
        <p role="alert" class="notice">Plusieurs pièces peuvent aller sur cette case : choisissez la pièce.</p>
      } @else if (entry.notice() === 'failed') {
        <p role="alert" class="notice">Le coup n'a pas pu être joué. Réessayez.</p>
      }
    </mat-card-content>
    </mat-card>
  `,
})
export class EnterGame {
  private readonly games = inject(Games);
  private readonly location = inject(Location);
  protected readonly orientation = signal<Orientation>('white');
  protected readonly moves = signal<PlayedMove[]>([]);
  /** How many moves are on the board: all of them, until the player goes back through the game. */
  protected readonly shown = linkedSignal({ source: this.moves, computation: (moves) => moves.length });
  protected readonly whitePlayer = signal<PlayerEntry>(NOT_TOLD);
  protected readonly blackPlayer = signal<PlayerEntry>(NOT_TOLD);
  protected readonly white = computed(() => nameOf(this.whitePlayer()));
  protected readonly black = computed(() => nameOf(this.blackPlayer()));
  protected readonly playersTold = computed(() => isTold(this.whitePlayer()) && isTold(this.blackPlayer()));
  /** The players are kept with the game, for good: they are recalled, and not asked for again. */
  protected readonly playersSaved = signal(false);
  /** A side saved complete with the game, while the other is still to be completed. */
  protected readonly whiteSet = signal(false);
  protected readonly blackSet = signal(false);
  private readonly form = viewChild<ElementRef<HTMLFormElement>>('form');
  /** The result the player chooses, when the board does not give it. */
  private readonly toldResult = signal<GameResult | undefined>(undefined);
  protected readonly keeping = signal<Keeping>('ready');
  /** The identity of the game on screen once it has been kept, even provisionally. */
  private keptId?: string;
  /** A saved game is being read back before its entry goes on. */
  private readonly takingUp = signal(false);
  private reading?: Subscription;
  protected readonly notTakenUp = signal(false);
  /** A game being kept, or kept, is no longer entered: only a new game gives the entry back. */
  protected readonly frozen = computed(
    () => this.takingUp() || this.keeping() === 'keeping' || this.keeping() === 'kept',
  );
  protected readonly pgnFileName = computed(() => fileNameOf(this.white(), this.black()));
  private readonly pgn = signal('');
  protected readonly pgnFile = computed(() => pgnFile(this.pgn()));

  protected readonly results: { result: GameResult; name: string }[] = [
    { result: 'WHITE_WINS', name: '1-0' },
    { result: 'BLACK_WINS', name: '0-1' },
    { result: 'DRAW', name: '½-½' },
  ];

  /** The game another move leads to, waiting for the player to agree to lose the moves that followed. */
  protected readonly replacement = signal<PlayedMove[] | undefined>(undefined);
  /** The player asked to erase the moves following the one on the board, and has not confirmed yet. */
  protected readonly erasing = signal(false);
  private readonly newGame = viewChild<string, ElementRef<HTMLElement>>('newGame', { read: ElementRef });
  /** Takes the last move back, or erases the moves following the one on the board. */
  private readonly correction = viewChild<string, ElementRef<HTMLElement>>('correction', { read: ElementRef });
  private readonly injector = inject(Injector);
  private readonly confirmation = viewChild<ElementRef<HTMLElement>>('confirmation');

  /** The players and the result of a game are told on screens of their own, away from the board. */
  protected readonly screen = signal<'entry' | 'end' | 'provisional'>('entry');
  protected readonly titles = { entry: 'Saisir une partie', end: 'Fin de partie', provisional: 'Sauvegarde provisoire' };
  private readonly submit = viewChild<string, ElementRef<HTMLElement>>('submit', { read: ElementRef });
  private readonly resultChoice = viewChild<string, ElementRef<HTMLElement>>('resultChoice', { read: ElementRef });

  /** The player double-clicked a move to propose a variation, which entry does not take. */
  protected readonly variationAsked = signal(false);

  protected readonly pieces = PROMOTION_PIECES;
  protected readonly entry = new BoardEntry(this.games, () => this.sansShown(), (moves) => this.write(moves));

  protected readonly players = computed(() => playersAround(this.white(), this.black(), this.orientation()));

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
    afterRenderEffect(() => this.confirmation()?.nativeElement.focus());
    // A screen opened to tell a game takes the focus to what is left to do: a name, the result, or saving.
    afterRenderEffect(() => {
      const screen = this.screen();
      if (screen === 'entry') return;
      const name = untracked(() => this.form())?.nativeElement.querySelector<HTMLElement>('input:invalid');
      const resultMissing = screen === 'end' && untracked(() => !this.result());
      (name ?? (resultMissing ? this.resultChoice() : this.submit())?.nativeElement)?.focus();
    });
    const saved = this.location.getState() as { id?: string } | null;
    if (saved?.id) this.takeUp(saved.id);
  }

  protected forgetPending(): void {
    this.replacement.set(undefined);
    this.erasing.set(false);
    this.variationAsked.set(false);
    this.entry.forgetPending();
  }

  protected replace(): void {
    this.enterGame(this.replacement()!);
    this.replacement.set(undefined);
  }

  protected endGame(): void {
    this.forgetPending();
    this.shown.set(this.moves().length);
    this.ended.set(true);
    this.screen.set('end');
  }

  /** Goes back to the board: a game stopped by mistake goes on. */
  protected resume(): void {
    this.reopen();
    this.keeping.set('ready');
    this.focusCorrection();
  }

  /** Takes the last move back, one played by mistake. The game is no longer over. */
  protected takeBack(): void {
    this.forgetPending();
    this.reopen();
    this.change(this.moves().slice(0, -1));
  }

  protected eraseFollowing(): void {
    this.forgetPending();
    this.reopen();
    this.change(this.moves().slice(0, this.shown()));
    this.focusCorrection();
  }

  protected giveUpErasing(): void {
    this.forgetPending();
    this.focusCorrection();
  }

  /** The question closed takes the focus with it: gives it back, once the screen shows where it can go. */
  private focusCorrection(): void {
    afterNextRender(() => (this.correction() ?? this.newGame())?.nativeElement.focus(), { injector: this.injector });
  }

  protected startOver(): void {
    this.forgetPending();
    this.reading?.unsubscribe();
    this.takingUp.set(false);
    // A reload then opens an empty entry, not the game left.
    this.location.replaceState(this.location.path(), '', {});
    this.keptId = undefined;
    this.notTakenUp.set(false);
    this.ended.set(false);
    this.screen.set('entry');
    this.moves.set([]);
    this.whitePlayer.set(NOT_TOLD);
    this.blackPlayer.set(NOT_TOLD);
    this.playersSaved.set(false);
    this.whiteSet.set(false);
    this.blackSet.set(false);
    this.toldResult.set(undefined);
    this.keeping.set('ready');
  }

  protected tellWhite(player: PlayerEntry): void {
    this.whitePlayer.set(player);
    this.keeping.set('ready');
  }

  protected tellBlack(player: PlayerEntry): void {
    this.blackPlayer.set(player);
    this.keeping.set('ready');
  }

  protected tellResult(event: Event): void {
    this.toldResult.set((event.target as HTMLSelectElement).value as GameResult);
    this.keeping.set('ready');
  }

  protected keep(event: Event): void {
    event.preventDefault();
    if (!this.playersTold()) return;
    const result = this.result();
    if (this.screen() === 'provisional') this.store('UNKNOWN');
    else if (this.over() && result) this.store(result);
  }

  /** A game still going on, to be finished later, is saved once its players are told. */
  protected askProvisionalSave(): void {
    this.forgetPending();
    this.screen.set('provisional');
  }

  private store(result: GameResult): void {
    this.forgetPending();
    this.keeping.set('keeping');
    const whiteElo = ratingOf(this.whitePlayer());
    const blackElo = ratingOf(this.blackPlayer());
    const game = {
      moves: this.sans(), white: this.white(), black: this.black(), result,
      ...(whiteElo && { whiteElo }), ...(blackElo && { blackElo }),
    };
    // An answer that comes after the game has changed says nothing of the game on screen.
    const stillShown = () => this.keeping() === 'keeping';
    const request = this.keptId ? this.games.keepAgain(this.keptId, game) : this.games.keep(game);
    request.subscribe({
      next: ({ id, pgn }) => {
        if (!stillShown()) return;
        this.keptId = id;
        this.playersSaved.set(true);
        this.pgn.set(pgn);
        this.keeping.set(result === 'UNKNOWN' ? 'saved' : 'kept');
        // A provisional save done, the entry of the game goes on.
        if (this.screen() === 'provisional') {
          this.screen.set('entry');
          this.focusCorrection();
        }
      },
      error: (error) =>
        stillShown() && this.keeping.set(refusalOf(error)),
    });
  }

  protected goTo(shown: number): void {
    this.forgetPending();
    this.shown.set(shown);
  }

  protected turnAround(): void {
    this.orientation.update((side) => (side === 'white' ? 'black' : 'white'));
  }

  private takeUp(id: string): void {
    this.takingUp.set(true);
    this.reading = this.games.variationsOf(id).pipe(
      switchMap(({ pgn }) => this.games.replay(pgn).pipe(map((replay) => ({ pgn, replay })))),
    ).subscribe({
      next: ({ pgn, replay }) => {
        this.takingUp.set(false);
        if (replay.kind !== 'replayed') return this.notTakenUp.set(true);
        if (replay.result !== 'UNKNOWN') return this.keeping.set('already-over');
        const player = (side: string) => playerWritten(tagOf(pgn, side), tagOf(pgn, `${side}Elo`));
        this.keptId = id;
        this.whitePlayer.set(player('White'));
        this.blackPlayer.set(player('Black'));
        this.playersSaved.set(this.playersTold());
        this.whiteSet.set(isTold(this.whitePlayer()));
        this.blackSet.set(isTold(this.blackPlayer()));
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
   * Writes down the game a move leads to. A move other than the next one replaces what followed, which the player is
   * asked about first: this is how a mistake is corrected, but variations wait for the game to be over.
   */
  private write(game: PlayedMove[]): void {
    if (this.moves().some((move, index) => index < game.length && move.san !== game[index].san)) {
      this.entry.forgetPending();
      this.replacement.set(game);
      return;
    }
    this.enterGame(game);
  }

  /** A move played on the board resumes the entry of a game over, whose result is to be told again. */
  private enterGame(game: PlayedMove[]): void {
    this.reopen();
    if (game.every((move, index) => move.san === this.moves()[index]?.san)) {
      this.shown.set(game.length);
      return;
    }
    this.change(game);
  }

  private reopen(): void {
    this.variationAsked.set(false);
    this.ended.set(false);
    this.screen.set('entry');
    this.toldResult.set(undefined);
  }

  private change(game: PlayedMove[]): void {
    this.moves.set(game);
    this.keeping.set('ready');
    if (this.checkmate()) this.screen.set('end');
  }
}
