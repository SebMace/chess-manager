import { Component, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatTableModule } from '@angular/material/table';
import { RouterLink } from '@angular/router';
import { ClubOfCommittee, Clubs } from '../ports/clubs';

@Component({
  selector: 'app-clubs-of-committee',
  imports: [RouterLink, MatButtonModule, MatCardModule, MatFormFieldModule, MatInputModule, MatTableModule],
  template: `
    <mat-card appearance="outlined" class="page-card" role="region" aria-labelledby="clubs-of-committee-title">
      <mat-card-content>
      <h2 id="clubs-of-committee-title">Clubs gérés par l'application</h2>
      <form class="search" novalidate (submit)="consult($event, committeeCode.value)">
        <mat-form-field appearance="outline" class="field">
          <mat-label>Numéro de votre département</mat-label>
          <input matInput id="committee-code" #committeeCode placeholder="ex. 45" />
        </mat-form-field>
        <button matButton="filled" type="submit">Afficher les clubs</button>
      </form>
      @if (shownClubs(); as clubs) {
        @if (clubs.length === 0) {
          <p class="notice" role="status">
            Aucun club n'est géré par l'application dans ce comité.
          </p>
        } @else {
          <div class="table-scroll">
            <table mat-table [dataSource]="$any(clubs)">
              <ng-container matColumnDef="column0">
                <th mat-header-cell *matHeaderCellDef scope="col">Club</th>
                <th mat-cell *matCellDef="let club" scope="row">{{ club.name }}</th>
              </ng-container>
              <ng-container matColumnDef="column1">
                <th mat-header-cell *matHeaderCellDef scope="col">Commune</th>
                <td mat-cell *matCellDef="let club">{{ club.commune }}</td>
              </ng-container>
              <ng-container matColumnDef="column2">
                <th mat-header-cell *matHeaderCellDef scope="col">Identifiant FFE</th>
                <td mat-cell *matCellDef="let club">{{ club.ffeClubId }}</td>
              </ng-container>
              <ng-container matColumnDef="column3">
                <th mat-header-cell *matHeaderCellDef scope="col">Horaires d'ouverture</th>
                <td mat-cell *matCellDef="let club">
                      <a matButton
                        [routerLink]="['/clubs', club.id, 'opening-hours']"
                        attr.aria-label="Horaires d'ouverture de {{ club.name }}"
                        >Horaires</a
                      ></td>
              </ng-container>
              <ng-container matColumnDef="column4">
                <th mat-header-cell *matHeaderCellDef scope="col">Membres</th>
                <td mat-cell *matCellDef="let club">
                      <a matButton
                        [routerLink]="['/clubs', club.id, 'members']"
                        attr.aria-label="Membres de {{ club.name }}"
                        >Membres</a
                      ></td>
              </ng-container>
              <ng-container matColumnDef="column5">
                <th mat-header-cell *matHeaderCellDef scope="col">Prospects</th>
                <td mat-cell *matCellDef="let club">
                      <a matButton
                        [routerLink]="['/clubs', club.id, 'prospects']"
                        attr.aria-label="Prospects de {{ club.name }}"
                        >Prospects</a
                      ></td>
              </ng-container>
              <tr mat-header-row *matHeaderRowDef="['column0', 'column1', 'column2', 'column3', 'column4', 'column5']"></tr>
              <tr mat-row *matRowDef="let row; columns: ['column0', 'column1', 'column2', 'column3', 'column4', 'column5']"></tr>
            </table>
          </div>
        }
      }
    </mat-card-content>
    </mat-card>
  `,
})
export class ClubsOfCommittee {
  private readonly clubs = inject(Clubs);
  protected readonly shownClubs = signal<readonly ClubOfCommittee[] | undefined>(undefined);

  protected consult(event: Event, committeeCode: string): void {
    event.preventDefault();
    this.clubs.ofCommittee(committeeCode).subscribe((clubs) => this.shownClubs.set(clubs));
  }
}
