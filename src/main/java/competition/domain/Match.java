package competition.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class Match {
    private final MatchId id;
    private final CompetitionId competition;
    private final int round;
    private final LocalDate date;
    private final Team home;
    private final Team away;
    private final List<BoardResult> results = new ArrayList<>();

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

    /** The team that receives has White on the odd boards and Black on the even boards. */
    public void recordResult(int board, Player homePlayer, Player awayPlayer, GameResult result) {
        boolean homeHasWhite = board % 2 == 1;
        results.add(homeHasWhite
                ? new BoardResult(board, homePlayer, awayPlayer, result)
                : new BoardResult(board, awayPlayer, homePlayer, result));
    }

    public List<BoardResult> results() {
        return results.stream().sorted(Comparator.comparingInt(BoardResult::board)).toList();
    }
}
