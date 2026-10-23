package competition.schedulematch;

import competition.domain.CompetitionId;
import competition.domain.MatchId;
import competition.domain.Team;
import competition.ports.MatchRepository;

import java.time.LocalDate;
import java.util.function.Supplier;

public class ScheduleMatch {
    public ScheduleMatch(MatchRepository matches, Supplier<MatchId> newMatchId) {
    }

    public MatchId scheduleMatch(CompetitionId competition, int round, LocalDate date, Team home, Team away) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
