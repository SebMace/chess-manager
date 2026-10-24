import { Observable } from 'rxjs';

/** What an administrator provides to create a competition. */
export interface NewCompetition {
  name: string;
  organizingLeague: string;
  boards: number;
}

/** A season is dated by the two years it spans: the season 2026-2027 begins in 2026 and ends in 2027. */
export interface Season {
  yearBegin: number;
  yearEnd: number;
}

/** A competition as the list of a season shows it. */
export interface CompetitionOfSeason {
  id: string;
  name: string;
  organizingLeague: string;
  boards: number;
}

/** The competitions of a season, which stays known when there is none. */
export interface SeasonCompetitions {
  season: Season;
  competitions: CompetitionOfSeason[];
}

/** A team as the calendar shows it: the name of its club and its number. */
export interface CalendarTeam {
  clubName: string;
  number: number;
}

/** A match of a round: its date, ISO written (2026-10-11), the team that receives and the team that visits. */
export interface CalendarMatch {
  date: string;
  home: CalendarTeam;
  away: CalendarTeam;
}

export interface CalendarRound {
  number: number;
  played: boolean;
  matches: CalendarMatch[];
}

/** The rounds of a competition that have at least one match, in the order of their numbers. */
export interface Calendar {
  rounds: CalendarRound[];
}

/** Port: what the competition screens need from the competitions managed by Chess Manager. */
export abstract class Competitions {
  abstract create(competition: NewCompetition): Observable<void>;

  abstract ofCurrentSeason(): Observable<SeasonCompetitions>;

  abstract calendarOf(competitionId: string): Observable<Calendar>;
}
