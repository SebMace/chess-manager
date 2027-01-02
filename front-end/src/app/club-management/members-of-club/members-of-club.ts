import { Component, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatTableModule } from '@angular/material/table';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { FfeIdAlreadyKnown, FideTitle, LicenseType, Member, Members } from '../ports/members';

const LICENSE_TYPES: readonly LicenseType[] = ['A', 'B'];

const FIDE_TITLES: readonly { code: FideTitle; name: string }[] = [
  { code: 'CM', name: 'Candidat Maître' },
  { code: 'MF', name: 'Maître FIDE' },
  { code: 'MI', name: 'Maître International' },
  { code: 'GMI', name: 'Grand Maître International' },
];

/** A member as the administrator is typing them: the rating is still the text of the field. */
interface MemberDraft {
  firstName: string;
  lastName: string;
  ffeId: string;
  licenseType: LicenseType;
  elo: string;
  fideTitle: FideTitle | '';
}

type RegistrationOutcome = { registered: string } | { knownFfeId: string } | 'refused';

@Component({
  selector: 'app-members-of-club',
  imports: [RouterLink, MatButtonModule, MatCardModule, MatFormFieldModule, MatInputModule, MatTableModule],
  template: `
    <mat-card appearance="outlined" class="page-card" role="region" aria-labelledby="members-title">
      <mat-card-content>
      <h2 id="members-title">Membres du club</h2>
      @if (shownMembers(); as members) {
        @if (members.length === 0) {
          <p class="notice" role="status">Ce club n'a pas encore de membre.</p>
        } @else {
          <div class="table-scroll">
            <table mat-table [dataSource]="$any(members)">
              <ng-container matColumnDef="column0">
                <th mat-header-cell *matHeaderCellDef scope="col">Nom</th>
                <th mat-cell *matCellDef="let member" scope="row">
                      {{ member.lastName }}
                      @if (member.fideTitle; as title) {
                        <abbr class="badge" [title]="titleName(title)">{{ title }}</abbr>
                      }</th>
              </ng-container>
              <ng-container matColumnDef="column1">
                <th mat-header-cell *matHeaderCellDef scope="col">Prénom</th>
                <td mat-cell *matCellDef="let member">{{ member.firstName }}</td>
              </ng-container>
              <ng-container matColumnDef="column2">
                <th mat-header-cell *matHeaderCellDef scope="col" class="numeric">Elo</th>
                <td mat-cell *matCellDef="let member" class="numeric">
                      @if (member.elo !== null) {
                        {{ member.elo }}
                      } @else {
                        <abbr title="non classé">NC</abbr>
                      }</td>
              </ng-container>
              <ng-container matColumnDef="column3">
                <th mat-header-cell *matHeaderCellDef scope="col">Identifiant FFE</th>
                <td mat-cell *matCellDef="let member">{{ member.ffeId }}</td>
              </ng-container>
              <ng-container matColumnDef="column4">
                <th mat-header-cell *matHeaderCellDef scope="col">Licence</th>
                <td mat-cell *matCellDef="let member">{{ member.licenseType }}</td>
              </ng-container>
              <tr mat-header-row *matHeaderRowDef="['column0', 'column1', 'column2', 'column3', 'column4']"></tr>
              <tr mat-row *matRowDef="let row; columns: ['column0', 'column1', 'column2', 'column3', 'column4']"></tr>
            </table>
          </div>
        }
      }
      <form (submit)="register($event)">
        <fieldset>
          <legend>Inscrire un joueur licencié</legend>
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
              <mat-label>Identifiant FFE</mat-label>
              <input matInput id="ffe-id" required autocomplete="off" placeholder="ex. K58213" [value]="draft().ffeId"
                     (input)="update({ ffeId: valueOf($event) })" />
            </mat-form-field>
            <mat-form-field appearance="outline" class="field">
              <mat-label>Licence</mat-label>
              <select matNativeControl id="license-type" (change)="update({ licenseType: licenseOf($event) })">
                @for (type of licenseTypes; track type) {
                  <option [value]="type" [selected]="type === draft().licenseType">{{ type }}</option>
                }
              </select>
            </mat-form-field>
            <mat-form-field appearance="outline" class="field">
              <mat-label>Titre FIDE</mat-label>
              <select matNativeControl id="fide-title" (change)="update({ fideTitle: titleOf($event) })">
                <option value="" [selected]="draft().fideTitle === ''">Aucun</option>
                @for (title of fideTitles; track title.code) {
                  <option [value]="title.code" [selected]="title.code === draft().fideTitle">
                    {{ title.code }} — {{ title.name }}
                  </option>
                }
              </select>
            </mat-form-field>
            <mat-form-field appearance="outline" class="field">
              <mat-label>Elo</mat-label>
              <input matInput id="elo" type="number" min="0" step="1" autocomplete="off" placeholder="facultatif"
                     [value]="draft().elo" (input)="update({ elo: valueOf($event) })" />
            </mat-form-field>
          </div>
          <div class="actions">
            <button matButton="filled" type="submit">Inscrire le joueur</button>
          </div>
        </fieldset>
        @if (outcome(); as outcome) {
          @if (outcome === 'refused' || 'knownFfeId' in outcome) {
            <p class="notice notice--failure" role="alert">
              @if (outcome === 'refused') {
                L'inscription n'a pas abouti : vérifiez les informations saisies.
              } @else {
                Un joueur est déjà inscrit avec l'identifiant FFE {{ outcome.knownFfeId }}.
              }
            </p>
          } @else {
            <p class="notice notice--success" role="status">{{ outcome.registered }} est maintenant membre du club.</p>
          }
        }
      </form>
      <a matButton routerLink="/">Retour aux clubs</a>
    </mat-card-content>
    </mat-card>
  `,
})
export class MembersOfClub {
  private readonly clubMembers = inject(Members);
  private readonly clubId = inject(ActivatedRoute).snapshot.paramMap.get('id') ?? '';
  protected readonly licenseTypes = LICENSE_TYPES;
  protected readonly fideTitles = FIDE_TITLES;
  protected readonly shownMembers = signal<readonly Member[] | undefined>(undefined);
  protected readonly draft = signal<MemberDraft>(emptyDraft());
  protected readonly outcome = signal<RegistrationOutcome | undefined>(undefined);

  constructor() {
    this.consult();
  }

  protected update(typed: Partial<MemberDraft>): void {
    this.draft.update((draft) => ({ ...draft, ...typed }));
    this.outcome.set(undefined);
  }

  protected register(event: Event): void {
    event.preventDefault();
    const member = trimmed(this.draft());
    this.clubMembers.register(this.clubId, member).subscribe({
      next: () => {
        this.outcome.set({ registered: `${member.firstName} ${member.lastName}` });
        this.draft.set(emptyDraft());
        this.consult();
      },
      error: (refusal: unknown) =>
        this.outcome.set(refusal instanceof FfeIdAlreadyKnown ? { knownFfeId: refusal.ffeId } : 'refused'),
    });
  }

  protected valueOf(event: Event): string {
    return (event.target as HTMLInputElement).value;
  }

  protected licenseOf(event: Event): LicenseType {
    return (event.target as HTMLSelectElement).value as LicenseType;
  }

  protected titleOf(event: Event): FideTitle | '' {
    return (event.target as HTMLSelectElement).value as FideTitle | '';
  }

  protected titleName(code: FideTitle): string {
    return FIDE_TITLES.find((title) => title.code === code)?.name ?? code;
  }

  private consult(): void {
    this.clubMembers.ofClub(this.clubId).subscribe((members) => this.shownMembers.set(members));
  }
}

function emptyDraft(): MemberDraft {
  return { firstName: '', lastName: '', ffeId: '', licenseType: 'A', elo: '', fideTitle: '' };
}

function trimmed(draft: MemberDraft): Member {
  return {
    firstName: draft.firstName.trim(),
    lastName: draft.lastName.trim(),
    ffeId: draft.ffeId.trim(),
    licenseType: draft.licenseType,
    elo: draft.elo.trim() === '' ? null : Number(draft.elo),
    fideTitle: draft.fideTitle === '' ? null : draft.fideTitle,
  };
}
