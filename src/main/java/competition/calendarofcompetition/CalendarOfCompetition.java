package competition.calendarofcompetition;

import competition.domain.CompetitionId;
import competition.ports.ClubNames;
import competition.ports.MatchRepository;

import java.util.List;

public class CalendarOfCompetition {
    public CalendarOfCompetition(MatchRepository matches, ClubNames clubs) {
    }

    public Calendar calendarOfCompetition(CompetitionId competition) {
        return new Calendar(List.of());
    }
}
