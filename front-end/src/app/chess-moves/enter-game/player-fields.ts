import { Component, input, model } from '@angular/core';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { PlayerEntry, ratingIsPossible } from '../notation/players';

/** The fields that tell one of the two players of a game. */
@Component({
  selector: 'app-player-fields',
  imports: [MatCheckboxModule, MatFormFieldModule, MatInputModule],
  template: `
    <fieldset>
      <legend>{{ side() }}</legend>
      <div class="fields">
        <mat-form-field appearance="outline">
          <mat-label>Nom</mat-label>
          <input matInput type="text" required [disabled]="disabled() || player().unnamed" [value]="player().lastName"
            (input)="write('lastName', $event)" />
        </mat-form-field>
        <mat-form-field appearance="outline">
          <mat-label>Prénom</mat-label>
          <input matInput type="text" required [disabled]="disabled() || player().unnamed" [value]="player().firstName"
            (input)="write('firstName', $event)" />
        </mat-form-field>
        <mat-form-field appearance="outline">
          <mat-label>Elo (facultatif)</mat-label>
          <input matInput type="text" inputmode="numeric" [disabled]="disabled() || player().unnamed"
            [value]="player().elo" (input)="write('elo', $event)" />
        </mat-form-field>
      </div>
      @if (!possible(player())) {
        <p role="alert" class="notice">Le classement Elo est un nombre entier positif.</p>
      }
      <mat-checkbox [disabled]="disabled()" [checked]="player().unnamed" (change)="leaveUnnamed($event.checked)">
        Ne pas nommer ce joueur
      </mat-checkbox>
    </fieldset>
  `,
})
export class PlayerFields {
  readonly side = input.required<string>();
  readonly disabled = input(false);
  readonly player = model.required<PlayerEntry>();
  protected readonly possible = ratingIsPossible;

  protected write(field: 'lastName' | 'firstName' | 'elo', event: Event): void {
    this.player.update((player) => ({ ...player, [field]: (event.target as HTMLInputElement).value }));
  }

  protected leaveUnnamed(unnamed: boolean): void {
    this.player.update((player) => ({ ...player, unnamed }));
  }
}
