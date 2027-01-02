import { HttpErrorResponse } from '@angular/common/http';
import { Router } from '@angular/router';
import { afterRenderEffect, Component, computed, DestroyRef, ElementRef, inject, signal, viewChild } from '@angular/core';
import { Observable, Subject, catchError, concatMap, defer, map, of } from 'rxjs';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { Location, NgTemplateOutlet } from '@angular/common';
import { ChessBoard, Orientation } from '../board/chess-board';
import { BoardEntry, PROMOTION_PIECES } from '../board-entry/board-entry';
import { inFrench, numbered } from '../notation/notation';
import { playersAround } from '../notation/players';
import { pgnFile, pgnFileNameOf, tagOf } from '../notation/pgn-file';
import { DownloadHelp } from '../download-help/download-help';
import { GameNavigation } from '../navigation/game-navigation';
import { MoveList } from '../move-list/move-list';
import { CommentNotice, MoveAnnotation } from '../move-annotation/move-annotation';
import { EVALUATIONS } from '../notation/evaluations';
import { JUDGEMENTS } from '../notation/judgements';
import { GameResult, Games, MoveJudgement, PlayedMove, PositionEvaluation, Replay, Variation, VariationMove, VariationStep } from '../ports/games';

const FINAL_SCORES: Record<GameResult, string | undefined> = {
  WHITE_WINS: '1-0 · Victoire des blancs',
  BLACK_WINS: '0-1 · Victoire des noirs',
  DRAW: '½-½ · Partie nulle',
  UNKNOWN: undefined,
};

type Outcome = Replay | { kind: 'none' } | { kind: 'empty' } | { kind: 'failed' };

/** A move played on the board instead of one of the game: a variation, once the player agrees to introduce it. */
interface Departure {
  insteadOf: number;
  move: PlayedMove;
  agreed: boolean;
}

/** A move the player can annotate: one of the game, by its half-move, or one of a proposed line. */
type AnnotatedMove = number | VariationStep;

const keyOf = (move: AnnotatedMove) => (typeof move === 'number' ? `${move}` : `${move.insteadOf}.${move.step}`);

/** How the list of moves shows a judgement. */
const markOf = (given: MoveJudgement | undefined) => {
  const judged = JUDGEMENTS.find(({ judgement }) => judgement === given);
  return { mark: judged?.sign, meaning: judged?.name.toLowerCase() };
};

/** How the list of moves shows an evaluation. */
const evaluationOf = (given: PositionEvaluation | undefined) => {
  const evaluated = EVALUATIONS.find(({ evaluation }) => evaluation === given);
  return evaluated && { sign: evaluated.sign, meaning: evaluated.name.toLowerCase() };
};

/** A proposed line as a score sheet writes it: black's answer follows without repeating the number. */
const writtenLine = (from: string, line: VariationMove[]) =>
  line.map((move, index) => {
    const written = numbered(index ? line[index - 1].position : from, inFrench(move.san));
    const [number, san] = written.split(' ');
    return { number: index && number.endsWith('...') ? '' : number, san, written, ...markOf(move.judgement) };
  });

/** The map with this value for the key, or without the key when there is no value. */
function withEntry<K, V>(map: ReadonlyMap<K, V>, key: K, value: V | undefined): ReadonlyMap<K, V> {
  const updated = new Map(map);
  if (value === undefined) updated.delete(key);
  else updated.set(key, value);
  return updated;
}

@Component({
  selector: 'app-replay-game',
  imports: [NgTemplateOutlet, ChessBoard, DownloadHelp, GameNavigation, MoveList, MoveAnnotation, MatButtonModule, MatCardModule, MatFormFieldModule, MatInputModule],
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
            @if (players().above; as player) {
              <p class="player">{{ player }}</p>
            }
            <app-chess-board [position]="position()" [orientation]="orientation()" [movable]="movable()"
              [redraw]="entry.redraw()" (moved)="entry.play($event)" (chosen)="entry.playTo($event)" />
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
            @if (departure(); as departure) {
              @if (!departure.agreed) {
                <div #question role="alertdialog" tabindex="-1" aria-labelledby="variation-question"
                  aria-describedby="variation-details" class="notice">
                  <p id="variation-question">Voulez-vous introduire une variante ?</p>
                  <div id="variation-details">
                    <p>{{ departed() }} à la place de {{ moves()[departure.insteadOf - 1].written }}.</p>
                    @if (replaced(); as replaced) {
                      <p>Elle remplacera la variante {{ replaced }}, avec ses commentaires et ses jugements.</p>
                    }
                  </div>
                  <div class="actions">
                    <button matButton="filled" type="button" (click)="introduce(departure)">Oui</button>
                    <button matButton type="button" (click)="giveUpDeparture()">Non</button>
                  </div>
                </div>
              }
            }
            <app-game-navigation [played]="ply()" [last]="lastPly()" (goTo)="walk($event)" (turned)="turnAround()" />
            @if (branch()) {
              <div class="controls">
                @if (atTheEndOfTheLine()) {
                  <button matButton="outlined" type="button" [disabled]="saving()" (click)="takeBack()">
                    Annuler le dernier coup
                  </button>
                }
                <button matButton="filled" type="button" (click)="backToGame()">Revenir à la partie</button>
              </div>
            }
            <p #shown class="caption" tabindex="-1" aria-live="polite">{{ caption() }}</p>
            @if (keptId) {
              <app-move-annotation [move]="annotatable()" [judgeable]="judgementsRead()" [commentable]="commentsRead()"
                [evaluable]="evaluationsRead() && !branch()" [evaluation]="evaluations().get(played())"
                [evaluationNotice]="evaluationNotice()" (evaluated)="evaluate($event)"
                [judgement]="shownJudgement()" [comment]="shownComment()"
                [judgementNotice]="judgementNotice()" [commentNotice]="commentNotice()"
                (judged)="judge($event)" (commented)="comment($event)" />
            }
            @if (unreadJudgements()) {
              <p role="alert" class="notice">Les jugements n'ont pas pu être lus. Réessayez.</p>
            }
            @if (unreadEvaluations()) {
              <p role="alert" class="notice">Les évaluations n'ont pas pu être lues. Réessayez.</p>
            }
            @if (unreadComments()) {
              <p role="alert" class="notice">Les commentaires n'ont pas pu être lus. Réessayez.</p>
            }
            @if (keptId && !over()) {
              <p class="hint">Terminez la saisie de la partie pour pouvoir ajouter des variantes.</p>
            } @else if (atTheEndOfTheLine()) {
              <p class="hint">Jouez la suite de la variante sur l'échiquier. Chaque coup est enregistré automatiquement.</p>
            } @else if (branch()) {
              <p class="hint">Pour continuer cette variante, affichez son dernier coup.</p>
            } @else if (variationsRead() && played() < moves().length) {
              <p class="hint">Jouez sur l'échiquier un autre coup que celui de la partie pour introduire une variante.</p>
            }
            @if (entry.notice() === 'illegal-move') {
              <p role="alert" class="notice">Ce coup est illégal.</p>
            } @else if (entry.notice() === 'several-pieces') {
              <p role="alert" class="notice">Plusieurs pièces peuvent aller sur cette case : choisissez la pièce.</p>
            } @else if (entry.notice() === 'failed') {
              <p role="alert" class="notice">Le coup n'a pas pu être joué. Réessayez.</p>
            }
            @if (notKept()) {
              <p role="alert" class="notice">La variante n'a pas été enregistrée. Réessayez.</p>
            }
            @if (unread()) {
              <p role="alert" class="notice">Les variantes n'ont pas pu être lues. Réessayez.</p>
            }
            <p class="credit">
              Pièces : <a href="https://commons.wikimedia.org/wiki/Category:SVG_chess_pieces/Standard">Wikimedia Commons</a>,
              CC BY-SA 3.0
            </p>
          </div>
          <app-move-list [moves]="moves()" [current]="branch()?.step ? 0 : played()"
            [currentInVariation]="branch()?.step ? branch() : undefined" [score]="finalScore()"
            (goTo)="goTo($event)" (goToVariation)="showLine($event)" />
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
            <textarea matInput id="pgn" #pgn rows="4" [value]="keptPgn() ?? openedWith" [readonly]="!!openedWith"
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
  private readonly router = inject(Router);
  protected readonly outcome = signal<Outcome>({ kind: 'none' });
  protected readonly played = signal(0);
  /** The PGN of the game on screen, which the text area may no longer hold. */
  private readonly shown = signal('');
  /** The PGN of the kept game consulted, with the lines proposed on it. */
  protected readonly keptPgn = signal<string | undefined>(undefined);
  private readonly pgnShown = computed(() => this.keptPgn() ?? this.shown());
  protected readonly file = computed(() => pgnFile(this.pgnShown()));
  protected readonly fileName = computed(() => pgnFileNameOf(this.pgnShown()));
  protected readonly copied = signal<'no' | 'done' | 'failed'>('no');
  protected readonly orientation = signal<Orientation>('white');

  /** The kept game the player chose to consult, if the screen was opened from the list. */
  private readonly opened = (inject(Location).getState() as { pgn?: string; id?: string } | null) ?? {};
  protected readonly openedWith = this.opened.pgn ?? '';
  /** Lines can be proposed on a kept game only. */
  protected readonly keptId = this.opened.id;

  private readonly variations = signal<Variation[]>([]);
  /** A line proposed replaces the one kept: none is taken before those kept are known. */
  protected readonly variationsRead = signal(false);
  protected readonly unread = signal(false);
  /**
   * The proposed line on the board: the board has left the game before the half-move `insteadOf`, and played
   * `step` moves of the line.
   */
  protected readonly branch = signal<VariationStep | undefined>(undefined);
  /** The move that leaves the game, from the moment it is played until the game holds it. */
  protected readonly departure = signal<Departure | undefined>(undefined);
  protected readonly saving = signal(false);
  protected readonly notKept = signal(false);
  private readonly question = viewChild<ElementRef<HTMLElement>>('question');
  private readonly shownCaption = viewChild<ElementRef<HTMLElement>>('shown');
  protected readonly pieces = PROMOTION_PIECES;
  /** The judgements kept, by half-move. */
  protected readonly judgements = signal<ReadonlyMap<number, MoveJudgement>>(new Map());
  /** A judgement given replaces the one kept: none is asked for before those kept are known. */
  protected readonly judgementsRead = signal(false);
  protected readonly unreadJudgements = signal(false);
  protected readonly judgementNotice = signal<'none' | 'saved' | 'failed'>('none');
  /** The evaluations kept, by the half-move that led to each position. */
  protected readonly evaluations = signal<ReadonlyMap<number, PositionEvaluation>>(new Map());
  protected readonly evaluationsRead = signal(false);
  protected readonly unreadEvaluations = signal(false);
  protected readonly evaluationNotice = signal<'none' | 'saved' | 'failed'>('none');
  /** The comments kept, by half-move. */
  private readonly comments = signal<ReadonlyMap<number, string>>(new Map());
  /** The comments typed and not kept yet: they stay on screen. */
  private readonly unsaved = signal<ReadonlyMap<string, string>>(new Map());
  protected readonly commentsRead = signal(false);
  protected readonly unreadComments = signal(false);
  protected readonly commentNotice = signal<CommentNotice | undefined>(undefined);
  /** The move on the board, whether the game or a proposed line holds it. */
  private readonly shownMove = computed<AnnotatedMove>(() => {
    const branch = this.branch();
    return branch ?? this.played();
  });
  protected readonly shownJudgement = computed(() => {
    const move = this.shownMove();
    return typeof move === 'number' ? this.judgements().get(move) : this.moveAt(move)?.judgement;
  });
  protected readonly shownComment = computed(() => {
    const move = this.shownMove();
    return this.unsaved().get(keyOf(move))
      ?? (typeof move === 'number' ? this.comments().get(move) : this.moveAt(move)?.comment) ?? '';
  });
  /** Each annotation or line rewrites the kept game: they are kept one after the other, in the order given. */
  private readonly annotations = new Subject<Observable<() => void>>();
  protected readonly entry = new BoardEntry(
    this.games,
    () => this.lineSoFar(),
    (moves) => this.follow(moves),
  );
  protected readonly atTheEndOfTheLine = computed(() => this.branch()?.step === this.line().length);
  /** The next move of a game can be replaced, and the last move of a line followed by another. */
  protected readonly movable = computed(() =>
    !!this.keptId && this.over() && this.variationsRead()
      && (this.branch() ? this.atTheEndOfTheLine() : this.played() < this.moves().length)
      && !this.departure() && !this.entry.promoting() && !this.saving());

  constructor() {
    if (this.openedWith) this.show(this.openedWith);
    if (this.keptId) {
      this.readVariations(this.keptId);
      this.readJudgements(this.keptId);
      this.readEvaluations(this.keptId);
      this.readComments(this.keptId);
      this.keepAnnotations(inject(DestroyRef));
    }
    afterRenderEffect(() => this.question()?.nativeElement.focus());
  }

  private readonly game = computed(() => {
    const result = this.outcome();
    return result.kind === 'replayed' ? result.game : undefined;
  });

  protected readonly finalScore = computed(() => {
    const result = this.outcome();
    return result.kind === 'replayed' ? FINAL_SCORES[result.result] : undefined;
  });

  /** A game without a result is still being entered: lines are proposed once it is over. */
  protected readonly over = computed(() => {
    const result = this.outcome();
    return result.kind === 'replayed' && result.result !== 'UNKNOWN';
  });

  protected readonly players = computed(() =>
    playersAround(tagOf(this.shown(), 'White'), tagOf(this.shown(), 'Black'), this.orientation()));

  private readonly positions = computed(() => {
    const game = this.game();
    return game ? [game.startingPosition, ...game.moves.map((move) => move.position)] : [];
  });

  /** The line proposed instead of the move where the board has left the game. */
  protected readonly line = computed(() => this.lineAt(this.branch()?.insteadOf));

  protected readonly position = computed(() => {
    const branch = this.branch();
    return this.departure()?.move.position
      ?? (branch ? this.line()[branch.step - 1].position : this.positions()[this.played()]);
  });

  /** How many moves lead to the position on the board: those of the game, then those of the proposed line. */
  protected readonly ply = computed(() => this.played() + (this.branch()?.step ?? 0));
  protected readonly lastPly = computed(() =>
    this.branch() ? this.played() + this.line().length : this.moves().length,
  );

  /** The move on the board when it can be annotated: one of a finished game that is kept, or of a line proposed on it. */
  protected readonly annotatable = computed(() => {
    const move = this.shownMove();
    // A line being saved may change: what is said of its moves waits for the answer.
    const changing = typeof move !== 'number' && this.saving();
    return this.over() && move !== 0 && !changing ? this.writtenOf(move) : undefined;
  });

  protected readonly moves = computed(() =>
    (this.game()?.moves ?? []).map((move, index) => {
      const before = this.positions()[index];
      const written = numbered(before, inFrench(move.san));
      const line = this.lineAt(index + 1);
      return {
        number: written.split(' ')[0],
        san: inFrench(move.san),
        written,
        ...markOf(this.judgements().get(index + 1)),
        evaluation: evaluationOf(this.evaluations().get(index + 1)),
        variation: line.length ? writtenLine(before, line) : undefined,
      };
    }),
  );

  protected readonly caption = computed(() => {
    const branch = this.branch();
    if (!branch) {
      return this.played() === 0 ? 'Position de départ' : `Après ${this.moves()[this.played() - 1].written}`;
    }
    const line = writtenLine(this.positions()[branch.insteadOf - 1], this.line());
    return `Variante : après ${line[branch.step - 1].written}`;
  });

  /** The move that leaves the game, as a score sheet writes it. */
  protected readonly departed = computed(() => {
    const departure = this.departure();
    return departure && writtenLine(this.positions()[departure.insteadOf - 1], [departure.move])[0].written;
  });

  /** The line that a new one would replace, as a score sheet writes it. */
  protected readonly replaced = computed(() => {
    const insteadOf = this.departure()?.insteadOf;
    const line = this.lineAt(insteadOf);
    return insteadOf && line.length
      ? writtenLine(this.positions()[insteadOf - 1], line).map(({ number, san, mark }) => `${number ? number + ' ' : ''}${san}${mark ?? ''}`).join(' ')
      : undefined;
  });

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
    navigator.clipboard.writeText(this.pgnShown()).then(
      () => this.copied.set('done'),
      () => this.copied.set('failed'),
    );
  }

  /** Shows a position of the game. */
  protected goTo(played: number): void {
    this.forgetMove();
    this.forgetNotices();
    this.commentNotice.set(undefined);
    this.branch.set(undefined);
    this.played.set(Math.max(0, Math.min(this.moves().length, played)));
  }

  protected showLine({ insteadOf, step }: VariationStep): void {
    this.goTo(insteadOf - 1);
    this.branch.set({ insteadOf, step });
  }

  /** The arrows follow the line on the board; back before it, they follow the game again. */
  protected walk(ply: number): void {
    const branch = this.branch();
    if (branch && ply > this.played()) {
      this.showLine({ insteadOf: branch.insteadOf, step: Math.min(ply - this.played(), this.line().length) });
    } else {
      this.goTo(ply);
    }
  }

  /** A move was played on the board: it goes on with the line shown, follows what is kept, or leaves the game. */
  private follow(moves: PlayedMove[]): void {
    const branch = this.branch();
    if (branch) return this.keep(branch.insteadOf, moves.slice(this.played()));
    const move = moves.at(-1)!;
    const insteadOf = this.played() + 1;
    if (move.position === this.positions()[insteadOf]) return this.goTo(insteadOf);
    if (move.position === this.lineAt(insteadOf)[0]?.position) return this.showLine({ insteadOf, step: 1 });
    this.departure.set({ insteadOf, move, agreed: false });
  }

  protected introduce(departure: Departure): void {
    this.departure.set({ ...departure, agreed: true });
    this.shownCaption()?.nativeElement.focus();
    this.keep(departure.insteadOf, [departure.move]);
  }

  /** The piece goes back where the game holds it. */
  protected giveUpDeparture(): void {
    this.forgetMove();
    this.shownCaption()?.nativeElement.focus();
  }

  protected takeBack(): void {
    this.entry.forgetPending();
    this.keep(this.branch()!.insteadOf, this.line().slice(0, -1));
  }

  protected backToGame(): void {
    this.goTo(this.branch()!.insteadOf);
  }

  private forgetMove(): void {
    this.departure.set(undefined);
    this.notKept.set(false);
    this.entry.forgetPending();
  }

  private readVariations(id: string): void {
    this.games.variationsOf(id).subscribe({
      next: ({ pgn, variations }) => {
        this.keptPgn.set(pgn);
        this.variations.set(variations);
        this.variationsRead.set(true);
      },
      // A game the player does not keep: deleted since, or consulted by someone else in this browser.
      error: (response: HttpErrorResponse) => {
        if (response.status === 404) this.router.navigate(['/games'], { replaceUrl: true });
        else this.unread.set(true);
      },
    });
  }

  protected judge(judgement: MoveJudgement | undefined): void {
    const move = this.shownMove();
    this.forgetNotices();
    this.annotations.next(defer(() => typeof move === 'number'
      ? this.games.judge(this.keptId!, move, judgement)
      : this.games.judgeInVariation(this.keptId!, move, judgement)).pipe(
      map(({ pgn }) => () => {
        this.judgementNotice.set('saved');
        this.keptPgn.set(pgn);
        if (typeof move === 'number') this.judgements.update((judgements) => withEntry(judgements, move, judgement));
        else this.annotateLine(move, { judgement });
      }),
      catchError(() => of(() => this.judgementNotice.set('failed'))),
    ));
  }

  protected evaluate(evaluation: PositionEvaluation | undefined): void {
    const move = this.played();
    this.forgetNotices();
    this.annotations.next(defer(() => this.games.evaluate(this.keptId!, move, evaluation)).pipe(
      map(({ pgn }) => () => {
        this.evaluationNotice.set('saved');
        this.keptPgn.set(pgn);
        this.evaluations.update((evaluations) => withEntry(evaluations, move, evaluation));
      }),
      catchError(() => of(() => this.evaluationNotice.set('failed'))),
    ));
  }

  /** What was told of the last judgement and of the last evaluation. */
  private forgetNotices(): void {
    this.judgementNotice.set('none');
    this.evaluationNotice.set('none');
  }

  protected comment(written: string): void {
    const move = this.shownMove();
    const key = keyOf(move);
    const named = this.writtenOf(move);
    const notice = (kind: CommentNotice['kind']) => this.commentNotice.set({ kind, move: named });
    this.commentNotice.set(undefined);
    this.unsaved.update((unsaved) => withEntry(unsaved, key, written));
    this.annotations.next(defer(() => typeof move === 'number'
      ? this.games.comment(this.keptId!, move, written)
      : this.games.commentInVariation(this.keptId!, move, written)).pipe(
      map((commenting) => () => {
        if (commenting.kind !== 'kept') return notice(commenting.kind);
        notice('saved');
        this.keptPgn.set(commenting.pgn);
        const comment = written.trim() || undefined;
        if (typeof move === 'number') this.comments.update((comments) => withEntry(comments, move, comment));
        else this.annotateLine(move, { comment });
        this.unsaved.update((unsaved) => (unsaved.get(key) === written ? withEntry(unsaved, key, undefined) : unsaved));
      }),
      catchError(() => of(() => notice('failed'))),
    ));
  }

  private readJudgements(id: string): void {
    this.games.judgementsOf(id).subscribe({
      next: (judged) => {
        this.judgements.set(new Map(judged.map(({ move, judgement }) => [move, judgement])));
        this.judgementsRead.set(true);
      },
      error: () => this.unreadJudgements.set(true),
    });
  }

  private readEvaluations(id: string): void {
    this.games.evaluationsOf(id).subscribe({
      next: (evaluated) => {
        this.evaluations.set(new Map(evaluated.map(({ move, evaluation }) => [move, evaluation])));
        this.evaluationsRead.set(true);
      },
      error: () => this.unreadEvaluations.set(true),
    });
  }

  private readComments(id: string): void {
    this.games.commentsOf(id).subscribe({
      next: (commented) => {
        this.comments.set(new Map(commented.map(({ move, comment }) => [move, comment])));
        this.commentsRead.set(true);
      },
      error: () => this.unreadComments.set(true),
    });
  }

  /** Leaving the screen drops no annotation: those waiting are still sent. */
  private keepAnnotations(destroyed: DestroyRef): void {
    this.annotations.pipe(concatMap((annotation) => annotation)).subscribe((show) => show());
    destroyed.onDestroy(() => this.annotations.complete());
  }

  private lineAt(insteadOf: number | undefined): VariationMove[] {
    return this.variations().find((variation) => variation.insteadOf === insteadOf)?.moves ?? [];
  }

  private moveAt({ insteadOf, step }: VariationStep): VariationMove | undefined {
    return this.lineAt(insteadOf)[step - 1];
  }

  private writtenOf(move: AnnotatedMove): string {
    if (typeof move === 'number') return this.moves()[move - 1].written;
    const line = writtenLine(this.positions()[move.insteadOf - 1], this.lineAt(move.insteadOf));
    return `${line[move.step - 1].written} (variante)`;
  }

  private annotateLine({ insteadOf, step }: VariationStep, said: Partial<VariationMove>): void {
    this.setLine(insteadOf, this.lineAt(insteadOf).map((move, index) => (index === step - 1 ? { ...move, ...said } : move)));
  }

  private setLine(insteadOf: number, moves: VariationMove[]): void {
    this.variations.update((variations) => [
      ...variations.filter((variation) => variation.insteadOf !== insteadOf),
      ...(moves.length ? [{ insteadOf, moves }] : []),
    ]);
  }

  /** The line as the game now holds it: the moves that did not change keep what is said about them. */
  private changeLine(insteadOf: number, line: PlayedMove[]): void {
    const before = this.lineAt(insteadOf);
    const changed = line.findIndex((move, index) => move.position !== before[index]?.position);
    const unchanged = changed < 0 ? line.length : changed;
    this.setLine(insteadOf, [...before.slice(0, unchanged), ...line.slice(unchanged)]);
    this.unsaved.update((unsaved) => new Map([...unsaved].filter(([key]) => {
      const [replaced, step] = key.split('.').map(Number);
      return step === undefined || replaced !== insteadOf || step <= unchanged;
    })));
  }

  private lineSoFar(): string[] {
    const game = this.game()!.moves.slice(0, this.played());
    return [...game, ...this.line().slice(0, this.branch()?.step ?? 0)].map((move) => move.san);
  }

  /** Saves the line instead of this move of the game: the screen changes once the game holds it. */
  private keep(insteadOf: number, line: PlayedMove[]): void {
    const branch = this.branch();
    const departure = this.departure();
    this.saving.set(true);
    this.notKept.set(false);
    this.forgetNotices();
    this.annotations.next(defer(() => this.games.propose(this.keptId!, insteadOf, line.map((move) => move.san))).pipe(
      map((proposal) => () => {
        this.saving.set(false);
        if (proposal.kind !== 'kept') return this.refuse();
        // The player may have gone elsewhere while the line was being saved.
        const shown = this.branch();
        const stayed = shown === branch && this.departure() === departure;
        this.keptPgn.set(proposal.pgn);
        this.changeLine(insteadOf, line);
        if (stayed) {
          this.departure.set(undefined);
          this.branch.set(line.length ? { insteadOf, step: line.length } : undefined);
        } else if (shown?.insteadOf === insteadOf) {
          const step = Math.min(shown.step, line.length);
          this.branch.set(step ? { insteadOf, step } : undefined);
        }
      }),
      catchError(() => of(() => {
        this.saving.set(false);
        this.refuse();
      })),
    ));
  }

  /** The piece goes back where the game holds it. */
  private refuse(): void {
    this.forgetMove();
    this.notKept.set(true);
  }

  protected turnAround(): void {
    this.orientation.update((side) => (side === 'white' ? 'black' : 'white'));
  }
}
