import { afterRenderEffect, Component, ElementRef, input, output, viewChild } from '@angular/core';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { JUDGEMENTS } from '../notation/judgements';
import { MoveJudgement } from '../ports/games';

/** What became of the last comment given, on the move it was given on. */
export interface CommentNotice {
  kind: 'saved' | 'failed' | 'unwritable';
  move: string;
}

/** What the player thinks of the move on the board. The list always shows the judgement that is kept. */
@Component({
  selector: 'app-move-annotation',
  imports: [MatFormFieldModule, MatInputModule],
  styles: `
    mat-form-field { width: 100%; margin-bottom: 0.75rem; }
  `,
  template: `
    @if (move(); as move) {
      <h3>Votre avis sur {{ move }}</h3>
      @if (judgeable()) {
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
      @if (commentable()) {
        <mat-form-field appearance="outline">
          <mat-label>Commentaire</mat-label>
          <textarea matInput #written rows="3" (change)="commented.emit(written.value)"></textarea>
          <mat-hint>Enregistré quand vous quittez le champ.</mat-hint>
        </mat-form-field>
      }
    }
    <!-- Always there, so that a screen reader hears what is written in them. -->
    <p role="status">{{ judgementNotice() === 'saved' ? 'Jugement enregistré.' : '' }}</p>
    <p role="status" class="comment-status">{{ commentNotice()?.kind === 'saved' ? 'Commentaire enregistré.' : '' }}</p>
    @if (judgementNotice() === 'failed') {
      <p role="alert" class="notice">Le jugement n'a pas été enregistré. Réessayez.</p>
    }
    @if (commentNotice()?.kind === 'failed') {
      <p role="alert" class="notice">Le commentaire de {{ commentNotice()!.move }} n'a pas été enregistré. Réessayez.</p>
    } @else if (commentNotice()?.kind === 'unwritable') {
      <p role="alert" class="notice">Un commentaire ne peut pas contenir « &#125; ».</p>
    }
  `,
})
export class MoveAnnotation {
  /** The move annotated, as a score sheet writes it; none when no move can be. */
  readonly move = input<string>();
  /** A field is shown once what the game holds is known. */
  readonly judgeable = input(false);
  readonly commentable = input(false);
  readonly judgement = input<MoveJudgement>();
  readonly comment = input('');
  readonly judgementNotice = input<'none' | 'saved' | 'failed'>('none');
  readonly commentNotice = input<CommentNotice>();
  readonly judged = output<MoveJudgement | undefined>();
  readonly commented = output<string>();

  protected readonly choices = JUDGEMENTS;
  private readonly select = viewChild<ElementRef<HTMLSelectElement>>('select');
  private readonly written = viewChild<ElementRef<HTMLTextAreaElement>>('written');

  constructor() {
    // A choice is shown as kept only once it is: after a failure, the list goes back to what the game holds.
    afterRenderEffect(() => {
      this.move();
      this.judgementNotice();
      const select = this.select()?.nativeElement;
      if (select) select.value = this.judgement() ?? '';
    });
    // The text typed is never taken back: it changes with the move, or with the comment of that move.
    afterRenderEffect(() => {
      this.move();
      const written = this.written()?.nativeElement;
      if (written) written.value = this.comment();
    });
  }

  protected choose(value: string): void {
    this.judged.emit((value || undefined) as MoveJudgement | undefined);
  }
}
