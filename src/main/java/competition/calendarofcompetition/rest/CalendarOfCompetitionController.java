package competition.calendarofcompetition.rest;

import competition.calendarofcompetition.Calendar;
import competition.calendarofcompetition.CalendarMatch;
import competition.calendarofcompetition.CalendarOfCompetition;
import competition.calendarofcompetition.CalendarRound;
import competition.calendarofcompetition.CalendarTeam;
import competition.domain.CompetitionId;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
public class CalendarOfCompetitionController {
    private final CalendarOfCompetition calendarOfCompetition;

    public CalendarOfCompetitionController(CalendarOfCompetition calendarOfCompetition) {
        this.calendarOfCompetition = calendarOfCompetition;
    }

    @GetMapping("/competitions/{competition}/calendar")
    public CalendarResponse of(@PathVariable UUID competition) {
        return CalendarResponse.of(calendarOfCompetition.calendarOfCompetition(new CompetitionId(competition)));
    }

    public record CalendarResponse(List<RoundResponse> rounds) {
        static CalendarResponse of(Calendar calendar) {
            return new CalendarResponse(calendar.rounds().stream().map(RoundResponse::of).toList());
        }
    }

    public record RoundResponse(int number, boolean played, List<MatchResponse> matches) {
        static RoundResponse of(CalendarRound round) {
            return new RoundResponse(round.number(), round.played(),
                    round.matches().stream().map(MatchResponse::of).toList());
        }
    }

    public record MatchResponse(LocalDate date, TeamResponse home, TeamResponse away) {
        static MatchResponse of(CalendarMatch match) {
            return new MatchResponse(match.date(), TeamResponse.of(match.home()), TeamResponse.of(match.away()));
        }
    }

    public record TeamResponse(String clubName, int number) {
        static TeamResponse of(CalendarTeam team) {
            return new TeamResponse(team.clubName(), team.number());
        }
    }
}
