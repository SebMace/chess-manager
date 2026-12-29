import { Component, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { Competitions, NewCompetition } from '../ports/competitions';
import { Invalid } from '../../shared/invalid';

type Problem = 'name' | 'organizingLeague' | 'boards';

type CreationOutcome =
  | { kind: 'none' }
  | { kind: 'created'; competition: string }
  | { kind: 'failed' };

@Component({
  selector: 'app-create-competition',
  imports: [Invalid, MatButtonModule, MatCardModule, MatFormFieldModule, MatInputModule],
  template: `
    <mat-card appearance="outlined" class="page-card" role="region" aria-labelledby="create-competition-title">
      <mat-card-content>
      <h2 id="create-competition-title">Créer une compétition</h2>
      <form
        novalidate
        (submit)="create($event, {
          name: competitionName.value,
          organizingLeague: organizingLeague.value,
          boards: boards.valueAsNumber,
        })"
      >
        <div class="fields">
          <mat-form-field appearance="outline" class="field field--wide required">
            <mat-label>Nom de la compétition</mat-label>
            <input matInput
              id="competition-name"
              #competitionName
              aria-required="true"
              placeholder="ex. Nationale 4"
              [appInvalid]="problems().has('name')"
              [aria-describedby]="problems().has('name') ? 'competition-name-error' : ''"
            />
            @if (problems().has('name')) {
              <mat-error id="competition-name-error">Le nom de la compétition est obligatoire.</mat-error>
            }
          </mat-form-field>
          <mat-form-field appearance="outline" class="field required">
            <mat-label>Ligue organisatrice</mat-label>
            <input matInput
              id="organizing-league"
              #organizingLeague
              aria-required="true"
              placeholder="ex. Centre-Val de Loire"
              [appInvalid]="problems().has('organizingLeague')"
              [aria-describedby]="problems().has('organizingLeague') ? 'organizing-league-error' : ''"
            />
            @if (problems().has('organizingLeague')) {
              <mat-error id="organizing-league-error">La ligue organisatrice est obligatoire.</mat-error>
            }
          </mat-form-field>
          <mat-form-field appearance="outline" class="field required">
            <mat-label>Nombre d'échiquiers</mat-label>
            <input matInput
              id="boards"
              #boards
              type="number"
              min="1"
              aria-required="true"
              placeholder="ex. 6"
              [appInvalid]="problems().has('boards')"
              [aria-describedby]="problems().has('boards') ? 'boards-error' : ''"
            />
            @if (problems().has('boards')) {
              <mat-error id="boards-error">Le nombre d'échiquiers doit être un entier d'au moins 1.</mat-error>
            }
          </mat-form-field>
        </div>
        <div class="actions">
          <button matButton="filled" type="submit">Créer la compétition</button>
        </div>
      </form>
      @let result = outcome();
      @if (result.kind === 'created') {
        <p role="status" class="notice notice--success">La compétition {{ result.competition }} a été créée.</p>
      } @else if (result.kind === 'failed') {
        <p role="status" class="notice notice--failure">La compétition n'a pas pu être créée. Réessayez.</p>
      }
    </mat-card-content>
    </mat-card>
  `,
})
export class CreateCompetition {
  private readonly competitions = inject(Competitions);
  protected readonly outcome = signal<CreationOutcome>({ kind: 'none' });
  protected readonly problems = signal<ReadonlySet<Problem>>(new Set());

  protected create(event: Event, competition: NewCompetition): void {
    event.preventDefault();
    this.problems.set(problemsOf(competition));
    if (this.problems().size > 0) return;
    this.competitions.create(competition).subscribe({
      next: () => this.outcome.set({ kind: 'created', competition: competition.name }),
      error: () => this.outcome.set({ kind: 'failed' }),
    });
  }
}

function problemsOf(competition: NewCompetition): ReadonlySet<Problem> {
  const problems = new Set<Problem>();
  if (!competition.name.trim()) problems.add('name');
  if (!competition.organizingLeague.trim()) problems.add('organizingLeague');
  if (!Number.isInteger(competition.boards) || competition.boards < 1) problems.add('boards');
  return problems;
}
