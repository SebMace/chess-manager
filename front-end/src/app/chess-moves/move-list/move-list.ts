import { afterRenderEffect, Component, ElementRef, input, output, viewChild } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';

/** A move as the list writes it: its number, then the move itself. */
export interface WrittenMove {
  number: string;
  san: string;
}

/** The moves of a game, each one a button that shows the position it leads to. */
@Component({
  selector: 'app-move-list',
  imports: [MatButtonModule],
  template: `
    <ol #list class="moves" aria-label="Coups">
      @for (move of moves(); track $index) {
        <li>
          <span class="number">{{ move.number }}</span>
          <button [matButton]="current() === $index + 1 ? 'filled' : 'text'" type="button"
            [attr.aria-current]="current() === $index + 1 ? 'step' : null" (click)="goTo.emit($index + 1)">{{ move.san }}</button>
        </li>
      }
      @if (score(); as score) {
        <li class="score">{{ score }}</li>
      }
    </ol>
  `,
})
export class MoveList {
  readonly moves = input.required<WrittenMove[]>();
  /** How many moves of the game are on the board: the last of them is the current one. */
  readonly current = input.required<number>();
  /** The score that closes the moves of a finished game. */
  readonly score = input<string>();
  readonly goTo = output<number>();

  private readonly list = viewChild.required<ElementRef<HTMLOListElement>>('list');

  constructor() {
    // The list follows the game: the move on the board stays in its middle, and only the list moves, not the page.
    afterRenderEffect(() => {
      this.moves();
      this.current();
      const list = this.list().nativeElement;
      const move = list.querySelector('[aria-current]')?.getBoundingClientRect();
      list.scrollTop = move
        ? list.scrollTop + move.top - list.getBoundingClientRect().top - (list.clientHeight - move.height) / 2
        : 0;
    });
  }
}
