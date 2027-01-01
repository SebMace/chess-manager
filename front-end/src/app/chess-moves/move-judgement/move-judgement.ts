import { afterRenderEffect, Component, ElementRef, input, output, viewChild } from '@angular/core';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { JUDGEMENTS } from '../notation/judgements';
import { MoveJudgement } from '../ports/games';

/** What the player thinks of the move on the board. The list always shows the judgement that is kept. */
@Component({
  selector: 'app-move-judgement',
  imports: [MatFormFieldModule, MatInputModule],
  styles: `
    mat-form-field { width: 100%; }
  `,
  template: `
    @if (move(); as move) {
      <h3>Votre avis sur {{ move }}</h3>
      <mat-form-field appearance="outline">
        <mat-label>Jugement du coup</mat-label>
        <select matNativeControl #select (change)="choose(select.value)">
          <option value="">Aucun</option>
          @for (choice of choices; track choice.judgement) {
            <option [value]="choice.judgement">{{ choice.name }} ({{ choice.sign }})</option>
          }
        </select>
      </mat-form-field>
    }
    <!-- Always there, so that a screen reader hears what is written in it. -->
    <p role="status">{{ notice() === 'saved' ? 'Jugement enregistré.' : '' }}</p>
    @if (notice() === 'failed') {
      <p role="alert" class="notice">Le jugement n'a pas été enregistré. Réessayez.</p>
    }
  `,
})
export class MoveJudgementField {
  /** The move judged, as a score sheet writes it; none when no move can be judged. */
  readonly move = input<string>();
  readonly judgement = input<MoveJudgement>();
  readonly notice = input<'none' | 'saved' | 'failed'>('none');
  readonly judged = output<MoveJudgement | undefined>();

  protected readonly choices = JUDGEMENTS;
  private readonly select = viewChild<ElementRef<HTMLSelectElement>>('select');

  constructor() {
    // A choice is shown as kept only once it is: after a failure, the list goes back to what the game holds.
    afterRenderEffect(() => {
      this.move();
      this.notice();
      const select = this.select()?.nativeElement;
      if (select) select.value = this.judgement() ?? '';
    });
  }

  protected choose(value: string): void {
    this.judged.emit((value || undefined) as MoveJudgement | undefined);
  }
}
