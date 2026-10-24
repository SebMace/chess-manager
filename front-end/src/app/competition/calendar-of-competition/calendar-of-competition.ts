import { Component, inject, signal } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { Calendar, CalendarTeam, Competitions } from '../ports/competitions';

@Component({
  selector: 'app-calendar-of-competition',
  styleUrl: './calendar-of-competition.css',
  template: `
    @if (shown(); as calendar) {
      <section class="card" aria-labelledby="calendar-title">
        <h2 id="calendar-title">Calendrier de la compétition</h2>
        @if (calendar.rounds.length === 0) {
          <p class="notice" role="status">Aucune rencontre n'est encore fixée.</p>
        }
        @for (round of calendar.rounds; track round.number) {
          <section class="round" [attr.aria-labelledby]="'round-' + round.number">
            <div class="round-heading">
              <h3 [id]="'round-' + round.number">Ronde {{ round.number }}</h3>
              <span class="badge">{{ round.played ? 'Jouée' : 'À jouer' }}</span>
            </div>
            <div class="table-scroll">
              <table>
                <thead>
                  <tr>
                    <th scope="col">Date</th>
                    <th scope="col">Équipe qui reçoit</th>
                    <th scope="col">Équipe visiteuse</th>
                  </tr>
                </thead>
                <tbody>
                  @for (match of round.matches; track $index) {
                    <tr>
                      <th scope="row">{{ longDate(match.date) }}</th>
                      <td>{{ teamName(match.home) }}</td>
                      <td>{{ teamName(match.away) }}</td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          </section>
        }
      </section>
    }
  `,
})
export class CalendarOfCompetition {
  protected readonly shown = signal<Calendar | undefined>(undefined);
  private readonly longDates = new Intl.DateTimeFormat('fr-FR', { dateStyle: 'long', timeZone: 'UTC' });

  constructor() {
    const competitionId = inject(ActivatedRoute).snapshot.paramMap.get('id') ?? '';
    inject(Competitions)
      .calendarOf(competitionId)
      .subscribe((calendar) => this.shown.set(calendar));
  }

  /** The date of a match is ISO written (2026-10-11); it is read as that day, whatever the time zone. */
  protected longDate(isoDate: string): string {
    return this.longDates.format(new Date(isoDate));
  }

  protected teamName(team: CalendarTeam): string {
    return `${team.clubName} ${team.number}`;
  }
}
