import { signal } from '@angular/core';
import { Observable, Subscription } from 'rxjs';
import { SquaresMove } from '../board/chess-board';
import { Entry, Games, PlayedMove, Promotion } from '../ports/games';

/** Why the move made on the board is not written down. */
export type Notice = 'none' | 'illegal-move' | 'several-pieces' | 'failed';

export const PROMOTION_PIECES: { promotion: Promotion; name: string }[] = [
  { promotion: 'QUEEN', name: 'Dame' },
  { promotion: 'ROOK', name: 'Tour' },
  { promotion: 'BISHOP', name: 'Fou' },
  { promotion: 'KNIGHT', name: 'Cavalier' },
];

/**
 * The moves a player makes on a board, written down through the games: one at a time, with the choice of the piece
 * a pawn becomes when a move asks for it.
 */
export class BoardEntry {
  readonly notice = signal<Notice>('none');
  /** How to play the move of a pawn once the player has chosen the piece it becomes. */
  readonly promoting = signal<((promotion: Promotion) => Observable<Entry>) | undefined>(undefined);
  /** Changes when the pieces have to be drawn again where the position says. */
  readonly redraw = signal(0);
  /** A move is on its way to being written down. */
  readonly waiting = signal(false);
  private asked?: Subscription;

  /**
   * @param lineSoFar the moves already played, in algebraic notation, up to the position on the board
   * @param written receives all the moves of that line followed by the move made
   */
  constructor(
    private readonly games: Games,
    private readonly lineSoFar: () => string[],
    private readonly written: (moves: PlayedMove[]) => void,
  ) {}

  play(move: SquaresMove): void {
    this.enter((promotion) => this.games.enter(this.lineSoFar(), { ...move, promotion }));
  }

  playTo(square: string): void {
    this.enter((promotion) => this.games.enterTo(this.lineSoFar(), square, promotion));
  }

  promote(promotion: Promotion): void {
    this.enter(this.promoting()!, promotion);
  }

  /** Gives up the move not written down yet: its answer would belong to a board the player has left. */
  forgetPending(): void {
    this.asked?.unsubscribe();
    this.waiting.set(false);
    this.notice.set('none');
    this.promoting.set(undefined);
    // A piece may stand where the player put it without the game holding that move.
    this.redraw.update((times) => times + 1);
  }

  private enter(ask: (promotion: Promotion) => Observable<Entry>, promotion: Promotion = 'NONE'): void {
    // One move at a time: a second one would be written after a game that does not hold the first yet.
    if (this.waiting()) return;
    this.waiting.set(true);
    this.notice.set('none');
    this.promoting.set(undefined);
    this.asked = ask(promotion).subscribe({
      next: (entry) => {
        this.waiting.set(false);
        if (entry.kind === 'entered') {
          this.written(entry.game.moves);
        } else if (entry.kind === 'promotion-required') this.promoting.set(ask);
        else this.refuse(entry.kind === 'no-piece' ? 'none' : entry.kind);
      },
      error: () => {
        this.waiting.set(false);
        this.refuse('failed');
      },
    });
  }

  private refuse(notice: Notice): void {
    this.notice.set(notice);
    this.redraw.update((times) => times + 1);
  }
}
