import { Component, ElementRef, OnDestroy, effect, inject, input, output, untracked, viewChild } from '@angular/core';
import { COLOR, Chessboard, INPUT_EVENT_TYPE, MoveInput } from 'cm-chessboard/src/Chessboard.js';

export type Orientation = 'white' | 'black';

/** The squares a player takes a piece from and puts it on. */
export interface SquaresMove {
  from: string;
  to: string;
}

/** Draws a position on a board with its coordinates; it knows no rule of chess. */
@Component({
  selector: 'app-chess-board',
  styles: ':host { display: block; width: 100%; max-width: 26rem; }',
  template: '<div #board role="img" [attr.aria-label]="\'Position : \' + position()"></div>',
})
export class ChessBoard implements OnDestroy {
  readonly position = input.required<string>();
  readonly orientation = input<Orientation>('white');
  /** Whether the player may move the pieces. */
  readonly movable = input(false);
  /** Changes when the pieces have to be drawn again where the position says. */
  readonly redraw = input(0);
  readonly moved = output<SquaresMove>();
  /** A square pressed that holds no piece the player could be picking up. */
  readonly chosen = output<string>();

  private readonly host = viewChild.required<ElementRef<HTMLElement>>('board');
  private board?: Chessboard;
  private picking = false;

  constructor() {
    // Two separate effects: turning the board redraws every piece, so it must follow the orientation only.
    effect(() => {
      const position = this.position();
      this.redraw();
      this.drawn(position).setPosition(position, true);
    });
    effect(() => {
      const color = this.orientation() === 'white' ? COLOR.white : COLOR.black;
      this.drawn(untracked(this.position)).setOrientation(color, true);
    });
    effect(() => {
      const movable = this.movable();
      const color = this.sideToMove(this.position());
      const board = this.drawn(untracked(this.position));
      if (board.isMoveInputEnabled()) board.disableMoveInput();
      this.picking = false;
      if (movable) board.enableMoveInput((event: MoveInput) => this.onMoveInput(event), color);
    });
    // Before the library sees the press, which would otherwise have already ended the move in progress.
    inject<ElementRef<HTMLElement>>(ElementRef).nativeElement
      .addEventListener('pointerdown', (event) => this.onPress(event), { capture: true });
  }

  private onMoveInput(event: MoveInput): boolean {
    if (event.type === INPUT_EVENT_TYPE.movingOverSquare) return true;
    this.picking = event.type === INPUT_EVENT_TYPE.moveInputStarted;
    if (event.type !== INPUT_EVENT_TYPE.validateMoveInput) return true;
    this.moved.emit({ from: event.squareFrom, to: event.squareTo! });
    // The piece stays where it was put; the rules have the last word through the position or a redraw.
    return true;
  }

  private onPress(event: Event): void {
    const square = (event.target as Element).getAttribute('data-square');
    if (!square || !this.movable() || this.picking) return;
    const piece = this.board?.getPiece(square);
    if (piece?.startsWith(this.sideToMove(this.position()))) return;
    this.chosen.emit(square);
  }

  private sideToMove(position: string): 'w' | 'b' {
    return position.split(' ')[1] as 'w' | 'b';
  }

  private drawn(position: string): Chessboard {
    return (this.board ??= new Chessboard(this.host().nativeElement, { position, assetsUrl: '/chessboard/' }));
  }

  ngOnDestroy(): void {
    this.board?.destroy();
  }
}
