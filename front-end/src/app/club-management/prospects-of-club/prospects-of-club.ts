import { Component, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatTableModule } from '@angular/material/table';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Prospect, Prospects } from '../ports/prospects';

/** A prospect as the administrator is typing them: an email left empty is still the text of the field. */
interface ProspectDraft {
  firstName: string;
  lastName: string;
  email: string;
}

const EMPTY_DRAFT: ProspectDraft = { firstName: '', lastName: '', email: '' };

@Component({
  selector: 'app-prospects-of-club',
  imports: [RouterLink, MatButtonModule, MatCardModule, MatFormFieldModule, MatInputModule, MatTableModule],
  template: `
    <mat-card appearance="outlined" class="page-card" role="region" aria-labelledby="prospects-title">
      <mat-card-content>
      <h2 id="prospects-title">Prospects du club</h2>
      @if (shownProspects(); as prospects) {
        @if (prospects.length === 0) {
          <p class="notice" role="status">Ce club n'a pas encore de prospect.</p>
        } @else {
          <div class="table-scroll">
            <table mat-table [dataSource]="$any(prospects)">
              <ng-container matColumnDef="lastName">
                <th mat-header-cell *matHeaderCellDef scope="col">Nom</th>
                <th mat-cell *matCellDef="let prospect" scope="row">{{ prospect.lastName }}</th>
              </ng-container>
              <ng-container matColumnDef="firstName">
                <th mat-header-cell *matHeaderCellDef scope="col">Prénom</th>
                <td mat-cell *matCellDef="let prospect">{{ prospect.firstName }}</td>
              </ng-container>
              <ng-container matColumnDef="email">
                <th mat-header-cell *matHeaderCellDef scope="col">Courriel</th>
                <td mat-cell *matCellDef="let prospect">{{ prospect.email ?? 'Non renseigné' }}</td>
              </ng-container>
              <tr mat-header-row *matHeaderRowDef="columns"></tr>
              <tr mat-row *matRowDef="let row; columns: columns"></tr>
            </table>
          </div>
        }
      }
      <form (submit)="register($event)">
        <fieldset>
          <legend>Inscrire un prospect</legend>
          <div class="fields">
            <mat-form-field appearance="outline" class="field">
              <mat-label>Prénom</mat-label>
              <input matInput id="first-name" required autocomplete="off" [value]="draft().firstName"
                     (input)="update({ firstName: valueOf($event) })" />
            </mat-form-field>
            <mat-form-field appearance="outline" class="field">
              <mat-label>Nom</mat-label>
              <input matInput id="last-name" required autocomplete="off" [value]="draft().lastName"
                     (input)="update({ lastName: valueOf($event) })" />
            </mat-form-field>
            <mat-form-field appearance="outline" class="field">
              <mat-label>Courriel</mat-label>
              <input matInput id="email" type="email" autocomplete="off" placeholder="facultatif"
                     [value]="draft().email" (input)="update({ email: valueOf($event) })" />
            </mat-form-field>
          </div>
          <div class="actions">
            <button matButton="filled" type="submit">Inscrire le prospect</button>
          </div>
        </fieldset>
        @if (outcome(); as outcome) {
          @if (outcome === 'refused') {
            <p class="notice notice--failure" role="alert">
              L'inscription n'a pas abouti : vérifiez les informations saisies.
            </p>
          } @else {
            <p class="notice notice--success" role="status">{{ outcome.registered }} est maintenant prospect du club.</p>
          }
        }
      </form>
      <a matButton routerLink="/">Retour aux clubs</a>
    </mat-card-content>
    </mat-card>
  `,
})
export class ProspectsOfClub {
  private readonly clubProspects = inject(Prospects);
  private readonly clubId = inject(ActivatedRoute).snapshot.paramMap.get('id') ?? '';
  protected readonly columns = ['lastName', 'firstName', 'email'];
  protected readonly shownProspects = signal<readonly Prospect[] | undefined>(undefined);
  protected readonly draft = signal<ProspectDraft>(EMPTY_DRAFT);
  protected readonly outcome = signal<{ registered: string } | 'refused' | undefined>(undefined);

  constructor() {
    this.consult();
  }

  protected update(typed: Partial<ProspectDraft>): void {
    this.draft.update((draft) => ({ ...draft, ...typed }));
    this.outcome.set(undefined);
  }

  protected register(event: Event): void {
    event.preventDefault();
    const prospect = asProspect(this.draft());
    this.clubProspects.register(this.clubId, prospect).subscribe({
      next: () => {
        this.outcome.set({ registered: `${prospect.firstName} ${prospect.lastName}` });
        this.draft.set(EMPTY_DRAFT);
        this.consult();
      },
      error: () => this.outcome.set('refused'),
    });
  }

  protected valueOf(event: Event): string {
    return (event.target as HTMLInputElement).value;
  }

  private consult(): void {
    this.clubProspects.ofClub(this.clubId).subscribe((prospects) => this.shownProspects.set(prospects));
  }
}

function asProspect(draft: ProspectDraft): Prospect {
  return {
    firstName: draft.firstName.trim(),
    lastName: draft.lastName.trim(),
    email: draft.email.trim() === '' ? null : draft.email.trim(),
  };
}
