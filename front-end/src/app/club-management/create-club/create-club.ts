import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { catchError, filter, of } from 'rxjs';
import { Clubs, FfeClubIdAlreadyUsed, NewClub } from '../ports/clubs';
import { Commune, Communes } from '../ports/communes';
import { DeliveryTown, Towns } from '../ports/towns';
import { Invalid } from '../../shared/invalid';
import { communesMatching } from './commune-search';
import { PostalAddressFields } from '../postal-address/postal-address-fields';
import { AddressProblem, NO_ADDRESS, PostalAddress, problemsOf } from '../postal-address/postal-address';

const REQUIRED_INFORMATION = ['committeeCode', 'ffeClubId', 'communeCode'] as const satisfies readonly (keyof NewClub)[];
type RequiredInformation = (typeof REQUIRED_INFORMATION)[number];

type CreationOutcome =
  | { kind: 'none' }
  | { kind: 'created'; club: string }
  | { kind: 'failed' }
  | { kind: 'ffeClubIdAlreadyUsed'; ffeClubId: string };

@Component({
  selector: 'app-create-club',
  imports: [PostalAddressFields, Invalid, MatButtonModule, MatCardModule, MatCheckboxModule, MatFormFieldModule, MatInputModule],
  template: `
    <mat-card appearance="outlined" class="page-card" role="region" aria-labelledby="create-club-title">
      <mat-card-content>
      <h2 id="create-club-title">Créer un club</h2>
      <form
        novalidate
        (submit)="create($event, {
          name: clubName.value,
          committeeCode: committeeCode.value,
          ffeClubId: ffeClubId.value,
          communeCode: chosenCommune()?.code ?? '',
          registeredOffice: registeredOffice(),
          playingVenue: playingVenue(),
        })"
      >
        <fieldset>
          <legend>Identité</legend>
          <div class="fields">
            <mat-form-field appearance="outline" class="field field--wide">
              <mat-label>Nom du club</mat-label>
              <input matInput id="club-name" #clubName autocomplete="organization" placeholder="ex. U.S. Orléans.Echecs" />
            </mat-form-field>
            <mat-form-field appearance="outline" class="field required">
              <mat-label>Code du comité</mat-label>
              <input matInput
                id="committee-code"
                #committeeCode
                aria-required="true"
                placeholder="ex. 45"
                [appInvalid]="missing().has('committeeCode')"
                [aria-describedby]="missing().has('committeeCode') ? 'committee-code-error' : ''"
              />
              @if (missing().has('committeeCode')) {
                <mat-error id="committee-code-error">Le code du comité est obligatoire.</mat-error>
              }
            </mat-form-field>
            <mat-form-field appearance="outline" class="field required">
              <mat-label>Identifiant FFE</mat-label>
              <input matInput
                id="ffe-club-id"
                #ffeClubId
                aria-required="true"
                placeholder="ex. G45001"
                [appInvalid]="missing().has('ffeClubId')"
                [aria-describedby]="missing().has('ffeClubId') ? 'ffe-club-id-error' : ''"
              />
              @if (missing().has('ffeClubId')) {
                <mat-error id="ffe-club-id-error">L'identifiant FFE est obligatoire.</mat-error>
              }
            </mat-form-field>
            <div class="field--wide commune">
              <mat-form-field appearance="outline" class="field field--wide required">
                <mat-label>Commune</mat-label>
                <input matInput
                  id="commune"
                  #commune
                  role="combobox"
                  aria-required="true"
                  aria-autocomplete="list"
                  aria-controls="commune-options"
                  autocomplete="off"
                  placeholder="ex. Orléans"
                  [attr.aria-expanded]="offeredCommunes().length > 0"
                  [attr.aria-activedescendant]="activeCommune() >= 0 ? 'commune-option-' + activeCommune() : null"
                  [appInvalid]="missing().has('communeCode')"
                  [aria-describedby]="missing().has('communeCode') ? 'commune-error' : ''"
                  (input)="typeCommune(commune.value, committeeCode.value)"
                  (keydown)="browseCommunes($event, commune)"
                />
                @if (missing().has('communeCode')) {
                  <mat-error id="commune-error">
                    {{ communeWritten() ? 'Choisissez la commune parmi celles proposées.' : 'La commune est obligatoire.' }}
                  </mat-error>
                }
              </mat-form-field>
              <ul
                id="commune-options"
                role="listbox"
                aria-label="Communes proposées"
                class="commune-options"
                [hidden]="offeredCommunes().length === 0"
              >
                @for (offered of offeredCommunes(); track offered.code) {
                  <li
                    role="option"
                    [id]="'commune-option-' + $index"
                    [attr.aria-selected]="$index === activeCommune()"
                    (click)="chooseCommune(offered, commune)"
                  >
                    {{ offered.name }}
                  </li>
                }
              </ul>
            </div>
          </div>
        </fieldset>
        <fieldset>
          <legend>Siège social</legend>
          <div class="fields">
            <app-postal-address-fields
              idPrefix="office"
              [address]="registeredOffice"
              [problems]="officeProblems()"
              [defaultTown]="townOfCommune()"
            />
          </div>
        </fieldset>
        <fieldset>
          <legend>Salle de jeu</legend>
          <div class="fields">
            <mat-checkbox class="field--wide" id="venue-at-office" [checked]="venueAtOffice()"
              (change)="venueAtOffice.set($event.checked)">La salle de jeu est au siège social</mat-checkbox>
            @if (!venueAtOffice()) {
              <app-postal-address-fields
                idPrefix="venue"
                [address]="venue"
                [problems]="venueProblems()"
                [defaultTown]="townOfCommune()"
              />
            }
          </div>
        </fieldset>
        <div class="actions">
          <button matButton="filled" type="submit">Créer le club</button>
        </div>
      </form>
      @let result = outcome();
      @if (result.kind === 'created') {
        <p role="status" class="notice notice--success">Le club {{ result.club }} a été créé.</p>
      } @else if (result.kind === 'failed') {
        <p role="status" class="notice notice--failure">Le club n'a pas pu être créé. Réessayez.</p>
      } @else if (result.kind === 'ffeClubIdAlreadyUsed') {
        <p role="status" class="notice notice--failure">
          Un club avec l'identifiant FFE {{ result.ffeClubId }} existe déjà.
        </p>
      }
    </mat-card-content>
    </mat-card>
  `,
})
export class CreateClub {
  private readonly clubs = inject(Clubs);
  protected readonly outcome = signal<CreationOutcome>({ kind: 'none' });
  protected readonly missing = signal<ReadonlySet<RequiredInformation>>(new Set());
  protected readonly officeProblems = signal<ReadonlySet<AddressProblem>>(new Set());
  protected readonly venueProblems = signal<ReadonlySet<AddressProblem>>(new Set());
  protected readonly venueAtOffice = signal(false);
  protected readonly registeredOffice = signal<PostalAddress>(NO_ADDRESS);
  protected readonly venue = signal<PostalAddress>(NO_ADDRESS);
  protected readonly playingVenue = computed(() => (this.venueAtOffice() ? this.registeredOffice() : this.venue()));

  private readonly communes = inject(Communes);
  private readonly communesOfCommittee = signal<readonly Commune[]>([]);
  private committeeOfCommunes = '';
  private readonly typedCommune = signal('');
  protected readonly chosenCommune = signal<Commune | null>(null);
  private readonly towns = inject(Towns);
  private readonly destroyRef = inject(DestroyRef);
  // A commune served under several towns proposes none of them: the administrator chooses.
  protected readonly townOfCommune = signal<DeliveryTown | null>(null);
  protected readonly activeCommune = signal(-1);
  protected readonly communeWritten = signal(false);
  protected readonly offeredCommunes = computed(() => communesMatching(this.communesOfCommittee(), this.typedCommune()));

  protected browseCommunes(event: KeyboardEvent, field: HTMLInputElement): void {
    const offered = this.offeredCommunes();
    if (offered.length === 0) return;
    if (event.key === 'ArrowDown') {
      event.preventDefault();
      this.activeCommune.update(active => Math.min(active + 1, offered.length - 1));
    } else if (event.key === 'ArrowUp') {
      event.preventDefault();
      this.activeCommune.update(active => Math.max(active - 1, 0));
    } else if (event.key === 'Escape') {
      this.typedCommune.set('');
      this.activeCommune.set(-1);
    } else if (event.key === 'Enter' && this.activeCommune() >= 0) {
      event.preventDefault();
      this.chooseCommune(offered[this.activeCommune()], field);
    }
  }

  protected chooseCommune(commune: Commune, field: HTMLInputElement): void {
    this.chosenCommune.set(commune);
    this.towns.ofCommune(commune.code).pipe(
      // The town is only a help: without it, the administrator still types the addresses freely.
      catchError(() => of([])),
      // Only the town of the commune still chosen is of any help.
      filter(() => this.chosenCommune() === commune),
      takeUntilDestroyed(this.destroyRef),
    ).subscribe(towns => this.townOfCommune.set(towns.length === 1 ? towns[0] : null));
    this.typedCommune.set('');
    this.activeCommune.set(-1);
    field.value = commune.name;
  }

  protected typeCommune(typed: string, committeeCode: string): void {
    if (this.chosenCommune()) this.forgetTownOfCommune();
    this.chosenCommune.set(null);
    this.communeWritten.set(typed.trim().length > 0);
    this.typedCommune.set(typed);
    this.activeCommune.set(-1);
    if (!committeeCode || committeeCode === this.committeeOfCommunes) return;
    this.committeeOfCommunes = committeeCode;
    this.communes.ofCommittee(committeeCode).subscribe(communes => this.communesOfCommittee.set(communes));
  }

  // The town and the postcode of the addresses follow the commune: changing the one chosen starts them afresh.
  private forgetTownOfCommune(): void {
    const withoutTown = (address: PostalAddress) => ({ ...address, town: '', postcode: '' });
    this.townOfCommune.set(null);
    this.registeredOffice.update(withoutTown);
    this.venue.update(withoutTown);
  }

  protected create(event: Event, club: NewClub): void {
    event.preventDefault();
    this.missing.set(new Set(REQUIRED_INFORMATION.filter((information) => !club[information])));
    this.officeProblems.set(problemsOf(club.registeredOffice));
    this.venueProblems.set(problemsOf(club.playingVenue));
    if (this.missing().size > 0 || this.officeProblems().size > 0 || this.venueProblems().size > 0) return;
    this.clubs.create(club).subscribe({
      next: () => this.outcome.set({ kind: 'created', club: club.name }),
      error: (refusal: unknown) =>
        this.outcome.set(
          refusal instanceof FfeClubIdAlreadyUsed
            ? { kind: 'ffeClubIdAlreadyUsed', ffeClubId: refusal.ffeClubId }
            : { kind: 'failed' },
        ),
    });
  }
}
