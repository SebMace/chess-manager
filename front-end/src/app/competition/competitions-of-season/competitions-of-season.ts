import { Component, inject, signal } from '@angular/core';
import { MatCardModule } from '@angular/material/card';
import { MatTableModule } from '@angular/material/table';
import { Competitions, SeasonCompetitions } from '../ports/competitions';

@Component({
  selector: 'app-competitions-of-season',
  imports: [MatCardModule, MatTableModule],
  template: `
    @if (shown(); as seen) {
      <mat-card appearance="outlined" class="page-card" role="region" aria-labelledby="competitions-title">
      <mat-card-content>
        <h2 id="competitions-title">Compétitions de la saison {{ seen.season.yearBegin }}-{{ seen.season.yearEnd }}</h2>
        @if (seen.competitions.length === 0) {
          <p class="notice" role="status">
            Aucune compétition pour la saison {{ seen.season.yearBegin }}-{{ seen.season.yearEnd }}.
          </p>
        } @else {
          <div class="table-scroll">
            <table mat-table [dataSource]="$any(seen.competitions)">
              <ng-container matColumnDef="column0">
                <th mat-header-cell *matHeaderCellDef scope="col">Compétition</th>
                <th mat-cell *matCellDef="let competition" scope="row">{{ competition.name }}</th>
              </ng-container>
              <ng-container matColumnDef="column1">
                <th mat-header-cell *matHeaderCellDef scope="col">Ligue organisatrice</th>
                <td mat-cell *matCellDef="let competition">{{ competition.organizingLeague }}</td>
              </ng-container>
              <ng-container matColumnDef="column2">
                <th mat-header-cell *matHeaderCellDef scope="col" class="numeric">Échiquiers</th>
                <td mat-cell *matCellDef="let competition" class="numeric">{{ competition.boards }}</td>
              </ng-container>
              <tr mat-header-row *matHeaderRowDef="['column0', 'column1', 'column2']"></tr>
              <tr mat-row *matRowDef="let row; columns: ['column0', 'column1', 'column2']"></tr>
            </table>
          </div>
        }
      </mat-card-content>
    </mat-card>
    }
  `,
})
export class CompetitionsOfSeason {
  protected readonly shown = signal<SeasonCompetitions | undefined>(undefined);

  constructor() {
    inject(Competitions)
      .ofCurrentSeason()
      .subscribe((seen) => this.shown.set(seen));
  }
}
