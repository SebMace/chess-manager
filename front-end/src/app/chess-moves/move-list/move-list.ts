import { afterRenderEffect, Component, ElementRef, input, output, viewChild } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { VariationStep } from '../ports/games';

/** A move as the list writes it: its number, then the move itself, and the line proposed instead of it, if any. */
export interface WrittenMove {
  number: string;
  san: string;
  /** The sign judging the move, and what it means. */
  mark?: string;
  meaning?: string;
  /** The sign evaluating the position the move leads to, and what it means. */
  evaluation?: { sign: string; meaning: string };
  variation?: WrittenMove[];
}

/** The moves of a game, each one a button that shows the position it leads to. */
@Component({
  selector: 'app-move-list',
  imports: [MatButtonModule],
  template: `
    <ol #list class="moves" aria-label="Coups">
      @for (move of moves(); track $index) {
        @let ply = $index + 1;
        <li [class.black]="move.number.endsWith('...')">
          <span class="number">{{ move.number }}</span>
          <button [matButton]="current() === ply ? 'filled' : 'text'" type="button"
            [attr.aria-current]="current() === ply ? 'step' : null"
            [attr.aria-label]="spoken(move)"
            (click)="choose($event); goTo.emit(ply)" (dblclick)="vary.emit(ply)">{{ move.san }}{{ move.mark }}{{ move.evaluation ? ' ' + move.evaluation.sign : '' }}</button>
        </li>
        @if (move.variation; as line) {
          <li class="variation">
            <span>(</span>
            @for (proposed of line; track $index) {
              @let step = $index + 1;
              @let shown = currentInVariation()?.insteadOf === ply && currentInVariation()?.step === step;
              @if (proposed.number) {
                <span class="number">{{ proposed.number }}</span>
              }
              <button [matButton]="shown ? 'filled' : 'text'" type="button" [attr.aria-current]="shown ? 'step' : null"
                [attr.aria-label]="spoken(proposed)"
                (click)="choose($event); goToVariation.emit({ insteadOf: ply, step })" (dblclick)="vary.emit(ply)">{{ proposed.san }}{{ proposed.mark }}</button>
            }
            <span>)</span>
          </li>
        }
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
  /** The move of a proposed line that is on the board, when the board leaves the game. */
  readonly currentInVariation = input<VariationStep>();
  /** The score that closes the moves of a finished game. */
  readonly score = input<string>();
  readonly goTo = output<number>();
  readonly goToVariation = output<VariationStep>();
  /** The player asks to propose another line instead of this move of the game, or to go on with it. */
  readonly vary = output<number>();

  private readonly list = viewChild.required<ElementRef<HTMLOListElement>>('list');
  /** A move chosen in the list is under the pointer: the list stays still, so that a double-click lands on it. */
  private chosen?: EventTarget | null;

  constructor() {
    // The list follows the game: the move on the board stays in its middle, and only the list moves, not the page.
    afterRenderEffect(() => {
      this.moves();
      this.current();
      this.currentInVariation();
      const list = this.list().nativeElement;
      const current = list.querySelector('[aria-current]');
      const underThePointer = current !== null && current === this.chosen;
      this.chosen = undefined;
      if (underThePointer) return;
      const move = current?.getBoundingClientRect();
      list.scrollTop = move
        ? list.scrollTop + move.top - list.getBoundingClientRect().top - (list.clientHeight - move.height) / 2
        : 0;
    });
  }

  /** What the signs of a move mean, for who hears the list; nothing to add to a move without a sign. */
  protected spoken({ san, mark, meaning, evaluation }: WrittenMove): string | null {
    return mark || evaluation
      ? [san + (mark ?? ''), meaning, evaluation?.meaning].filter((said) => said).join(', ')
      : null;
  }

  protected choose(event: Event): void {
    this.chosen = event.currentTarget;
  }
}
