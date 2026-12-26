import { Component, ElementRef, OnDestroy, effect, input, untracked, viewChild } from '@angular/core';
import { COLOR, Chessboard } from 'cm-chessboard/src/Chessboard.js';

export type Orientation = 'white' | 'black';

/** Draws a position on a board with its coordinates; it knows no rule of chess. */
@Component({
  selector: 'app-chess-board',
  styles: ':host { display: block; width: 100%; max-width: 26rem; }',
  template: '<div #board role="img" [attr.aria-label]="\'Position : \' + position()"></div>',
})
export class ChessBoard implements OnDestroy {
  readonly position = input.required<string>();
  readonly orientation = input<Orientation>('white');

  private readonly host = viewChild.required<ElementRef<HTMLElement>>('board');
  private board?: Chessboard;

  constructor() {
    // Two separate effects: turning the board redraws every piece, so it must follow the orientation only.
    effect(() => {
      const position = this.position();
      this.drawn(position).setPosition(position, true);
    });
    effect(() => {
      const color = this.orientation() === 'white' ? COLOR.white : COLOR.black;
      this.drawn(untracked(this.position)).setOrientation(color, true);
    });
  }

  private drawn(position: string): Chessboard {
    return (this.board ??= new Chessboard(this.host().nativeElement, { position, assetsUrl: '/chessboard/' }));
  }

  ngOnDestroy(): void {
    this.board?.destroy();
  }
}
