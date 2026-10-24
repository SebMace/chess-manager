package competition.calendarofcompetition;

import competition.domain.CompetitionId;
import competition.domain.Match;
import competition.domain.Team;
import competition.ports.ClubNames;
import competition.ports.MatchRepository;

import java.util.List;

public class CalendarOfCompetition {
    private final MatchRepository matches;
    private final ClubNames clubs;

    public CalendarOfCompetition(MatchRepository matches, ClubNames clubs) {
        this.matches = matches;
        this.clubs = clubs;
    }

    public Calendar calendarOfCompetition(CompetitionId competition) {
        return new Calendar(matches.inCompetition(competition).stream()
                .map(match -> new CalendarRound(match.round(), false, List.of(calendarMatch(match))))
                .toList());
    }

    private CalendarMatch calendarMatch(Match match) {
        return new CalendarMatch(match.date(), calendarTeam(match.home()), calendarTeam(match.away()));
    }

    private CalendarTeam calendarTeam(Team team) {
        return new CalendarTeam(clubs.nameOf(team.club()), team.number());
    }
}
