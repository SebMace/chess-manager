import { Component, input, output } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatTooltipModule } from '@angular/material/tooltip';

/** The buttons that go through the moves of a game and turn the board around. */
@Component({
  selector: 'app-game-navigation',
  imports: [MatButtonModule, MatIconModule, MatTooltipModule],
  styles: `
    :host { display: flex; flex-wrap: wrap; justify-content: center; gap: 0.5rem; margin-top: 0.75rem; }
    .step:not(:disabled) { background: var(--mat-sys-secondary-container); }
  `,
  // The icons are drawn here: no icon font is fetched from a third party, and nothing is to be trusted as HTML.
  template: `
    <button matIconButton type="button" aria-label="Début" matTooltip="Début"
      [disabled]="played() === 0" (click)="goTo.emit(0)">
      <mat-icon><svg viewBox="0 0 24 24"><path d="M18.4 16.6 13.8 12l4.6-4.6L17 6l-6 6 6 6zM6 6h2v12H6z" /></svg></mat-icon>
    </button>
    <button matIconButton type="button" class="step" aria-label="Coup précédent" matTooltip="Coup précédent"
      [disabled]="played() === 0" (click)="goTo.emit(played() - 1)">
      <mat-icon><svg viewBox="0 0 24 24"><path d="M15.4 7.4 14 6l-6 6 6 6 1.4-1.4L10.8 12z" /></svg></mat-icon>
    </button>
    <button matIconButton type="button" class="step" aria-label="Coup suivant" matTooltip="Coup suivant"
      [disabled]="played() === last()" (click)="goTo.emit(played() + 1)">
      <mat-icon><svg viewBox="0 0 24 24"><path d="M10 6 8.6 7.4 13.2 12l-4.6 4.6L10 18l6-6z" /></svg></mat-icon>
    </button>
    <button matIconButton type="button" aria-label="Fin" matTooltip="Fin"
      [disabled]="played() === last()" (click)="goTo.emit(last())">
      <mat-icon><svg viewBox="0 0 24 24"><path d="M5.6 7.4 10.2 12l-4.6 4.6L7 18l6-6-6-6zM16 6h2v12h-2z" /></svg></mat-icon>
    </button>
    <button matIconButton type="button" aria-label="Retourner" matTooltip="Retourner l'échiquier" (click)="turned.emit()">
      <mat-icon><svg viewBox="0 0 24 24"><path d="M16 17V10h-2v7h-3l4 4 4-4zM9 3 5 7h3v7h2V7h3z" /></svg></mat-icon>
    </button>
  `,
})
export class GameNavigation {
  /** How many moves of the game are on the board. */
  readonly played = input.required<number>();
  readonly last = input.required<number>();
  readonly goTo = output<number>();
  readonly turned = output<void>();
}
