package competition.calendarofcompetition;

import competition.domain.CompetitionId;
import competition.domain.Match;
import competition.domain.Team;
import competition.ports.ClubNames;
import competition.ports.MatchRepository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class CalendarOfCompetition {
    private final MatchRepository matches;
    private final ClubNames clubs;

    public CalendarOfCompetition(MatchRepository matches, ClubNames clubs) {
        this.matches = matches;
        this.clubs = clubs;
    }

    public Calendar calendarOfCompetition(CompetitionId competition) {
        Map<Integer, List<CalendarMatch>> matchesByRound = matches.inCompetition(competition).stream()
                .collect(Collectors.groupingBy(Match::round, LinkedHashMap::new,
                        Collectors.mapping(this::calendarMatch, Collectors.toList())));
        return new Calendar(matchesByRound.entrySet().stream()
                .map(round -> new CalendarRound(round.getKey(), false, round.getValue()))
                .toList());
    }

    private CalendarMatch calendarMatch(Match match) {
        return new CalendarMatch(match.date(), calendarTeam(match.home()), calendarTeam(match.away()));
    }

    private CalendarTeam calendarTeam(Team team) {
        return new CalendarTeam(clubs.nameOf(team.club()), team.number());
    }
}
