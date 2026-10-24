package competition.domain;

import java.time.LocalDate;
import java.util.List;

public class Match {
    private final MatchId id;
    private final CompetitionId competition;
    private final int round;
    private final LocalDate date;
    private final Team home;
    private final Team away;

    public Match(MatchId id, CompetitionId competition, int round, LocalDate date, Team home, Team away) {
        this.id = id;
        this.competition = competition;
        this.round = round;
        this.date = date;
        this.home = home;
        this.away = away;
    }

    public MatchId id() { return id; }
    public CompetitionId competition() { return competition; }
    public int round() { return round; }
    public LocalDate date() { return date; }
    public Team home() { return home; }
    public Team away() { return away; }

    public List<BoardResult> results() {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
