package competition.schedulematch;

import competition.domain.CompetitionId;
import competition.domain.Match;
import competition.domain.MatchId;
import competition.domain.Team;
import competition.ports.MatchRepository;

import java.time.LocalDate;
import java.util.function.Supplier;

public class ScheduleMatch {
    private final MatchRepository matches;
    private final Supplier<MatchId> newMatchId;

    public ScheduleMatch(MatchRepository matches, Supplier<MatchId> newMatchId) {
        this.matches = matches;
        this.newMatchId = newMatchId;
    }

    public MatchId scheduleMatch(CompetitionId competition, int round, LocalDate date, Team home, Team away) {
        MatchId id = newMatchId.get();
        matches.save(new Match(id, competition, round, date, home, away));
        return id;
    }
}
