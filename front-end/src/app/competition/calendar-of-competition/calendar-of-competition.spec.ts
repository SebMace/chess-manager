import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ActivatedRoute, convertToParamMap } from '@angular/router';
import { CalendarOfCompetition } from './calendar-of-competition';
import { Competitions } from '../ports/competitions';
import { HttpCompetitions } from '../http/http-competitions';

const CALENDAR = '/api/competitions/competition-1/calendar';

const OCTOBER_MATCH = {
  date: '2026-10-11',
  home: { clubName: 'Les Cavaliers de la Loire', number: 1 },
  away: { clubName: 'Pithiviers Roque Club', number: 1 },
};

describe('CalendarOfCompetition', () => {
  let fixture: ComponentFixture<CalendarOfCompetition>;
  let page: HTMLElement;

  async function openCalendar(rounds: unknown[]): Promise<void> {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: ActivatedRoute, useValue: { snapshot: { paramMap: convertToParamMap({ id: 'competition-1' }) } } },
        { provide: Competitions, useClass: HttpCompetitions },
      ],
    });
    fixture = TestBed.createComponent(CalendarOfCompetition);
    const server = TestBed.inject(HttpTestingController);
    page = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
    server.expectOne({ method: 'GET', url: CALENDAR }).flush({ rounds });
    await fixture.whenStable();
  }

  it('shows the administrator the rounds of the competition, to be played, with their matches', async () => {
    await openCalendar([{ number: 1, played: false, matches: [OCTOBER_MATCH] }]);

    expect(page.querySelector('h2')?.textContent).toBe('Calendrier de la compétition');
    expect(shownRounds(page)).toEqual([
      {
        title: 'Ronde 1',
        status: 'À jouer',
        matches: [['11 octobre 2026', 'Les Cavaliers de la Loire 1', 'Pithiviers Roque Club 1']],
      },
    ]);
  });

  it('tells the administrator that no match is scheduled yet, when the competition has no round', async () => {
    await openCalendar([]);

    expect(page.querySelector('h2')?.textContent).toBe('Calendrier de la compétition');
    expect(page.textContent).toContain("Aucune rencontre n'est encore fixée.");
    expect(shownRounds(page)).toEqual([]);
  });
});

function shownRounds(page: HTMLElement) {
  return Array.from(page.querySelectorAll('section.round')).map((round) => ({
    title: round.querySelector('h3')?.textContent?.trim(),
    status: round.querySelector('.badge')?.textContent?.trim(),
    matches: Array.from(round.querySelectorAll('tbody tr')).map((row) =>
      Array.from(row.querySelectorAll('th, td')).map((cell) => cell.textContent?.trim() ?? ''),
    ),
  }));
}
