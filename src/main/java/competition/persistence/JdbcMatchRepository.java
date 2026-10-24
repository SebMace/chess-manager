package competition.persistence;

import competition.domain.BoardResult;
import competition.domain.ClubId;
import competition.domain.CompetitionId;
import competition.domain.FfeId;
import competition.domain.GameResult;
import competition.domain.Match;
import competition.domain.MatchId;
import competition.domain.Player;
import competition.domain.Team;
import competition.ports.MatchRepository;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionOperations;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

public class JdbcMatchRepository implements MatchRepository {
    private static final String SELECT_MATCHES = """
            SELECT id, competition_id, round_number, match_date, home_club_id, home_team_number,
                   away_club_id, away_team_number
            FROM competition_match""";
    private final JdbcClient jdbc;
    private final TransactionOperations transactions;

    public JdbcMatchRepository(JdbcClient jdbc, TransactionOperations transactions) {
        this.jdbc = jdbc;
        this.transactions = transactions;
    }

    @Override
    public Optional<Match> find(MatchId matchId) {
        return jdbc.sql(SELECT_MATCHES + " WHERE id = :id")
                .param("id", matchId.matchId())
                .query(JdbcMatchRepository::row)
                .optional()
                .map(row -> row.match(resultsOf(matchId)));
    }

    @Override
    public List<Match> inCompetition(CompetitionId competition) {
        Map<MatchId, List<BoardResult>> results = resultsInCompetition(competition);
        return jdbc.sql(SELECT_MATCHES + " WHERE competition_id = :competition")
                .param("competition", competition.competitionId())
                .query(JdbcMatchRepository::row)
                .list().stream()
                .map(row -> row.match(results.getOrDefault(row.id(), List.of())))
                .toList();
    }

    /** The match and its boards are saved in one transaction: a match is never kept with only some of its boards. */
    @Override
    public void save(Match match) {
        transactions.executeWithoutResult(transaction -> {
            jdbc.sql("""
                            INSERT INTO competition_match (id, competition_id, round_number, match_date, home_club_id,
                                                           home_team_number, away_club_id, away_team_number)
                            VALUES (:id, :competition, :round, :date, :homeClub, :homeNumber, :awayClub, :awayNumber)
                            ON CONFLICT (id) DO NOTHING""")
                    .param("id", match.id().matchId())
                    .param("competition", match.competition().competitionId())
                    .param("round", match.round())
                    .param("date", match.date())
                    .param("homeClub", match.home().club().clubId())
                    .param("homeNumber", match.home().number())
                    .param("awayClub", match.away().club().clubId())
                    .param("awayNumber", match.away().number())
                    .update();
            jdbc.sql("DELETE FROM competition_match_board WHERE match_id = :match")
                    .param("match", match.id().matchId())
                    .update();
            match.results().forEach(result -> insert(match.id(), result));
        });
    }

    private void insert(MatchId match, BoardResult result) {
        jdbc.sql("""
                        INSERT INTO competition_match_board (match_id, board, white_ffe_id, white_name, white_rating,
                                                             black_ffe_id, black_name, black_rating, result)
                        VALUES (:match, :board, :whiteFfeId, :whiteName, :whiteRating,
                                :blackFfeId, :blackName, :blackRating, :result)""")
                .param("match", match.matchId())
                .param("board", result.board())
                .param("whiteFfeId", result.white().ffeId().value())
                .param("whiteName", result.white().name())
                .param("whiteRating", result.white().rating().orElse(null))
                .param("blackFfeId", result.black().ffeId().value())
                .param("blackName", result.black().name())
                .param("blackRating", result.black().rating().orElse(null))
                .param("result", result.result().name())
                .update();
    }

    private List<BoardResult> resultsOf(MatchId match) {
        return jdbc.sql("""
                        SELECT board, white_ffe_id, white_name, white_rating, black_ffe_id, black_name, black_rating,
                               result
                        FROM competition_match_board WHERE match_id = :match ORDER BY board""")
                .param("match", match.matchId())
                .query(JdbcMatchRepository::boardResult)
                .list();
    }

    /** The results of every match of the competition in one query, rather than one query per match. */
    private Map<MatchId, List<BoardResult>> resultsInCompetition(CompetitionId competition) {
        return jdbc.sql("""
                        SELECT board.match_id, board.board, board.white_ffe_id, board.white_name, board.white_rating,
                               board.black_ffe_id, board.black_name, board.black_rating, board.result
                        FROM competition_match_board board JOIN competition_match match ON match.id = board.match_id
                        WHERE match.competition_id = :competition ORDER BY board.board""")
                .param("competition", competition.competitionId())
                .query((row, rowNumber) -> Map.entry(new MatchId(row.getObject("match_id", UUID.class)),
                        boardResult(row, rowNumber)))
                .list().stream()
                .collect(Collectors.groupingBy(Map.Entry::getKey,
                        Collectors.mapping(Map.Entry::getValue, Collectors.toList())));
    }

    /** What the match table holds; the results of the boards live in a table of their own. */
    private record MatchRow(MatchId id, CompetitionId competition, int round, LocalDate date, Team home, Team away) {
        Match match(List<BoardResult> results) {
            return Match.reconstitute(id, competition, round, date, home, away, results);
        }
    }

    private static MatchRow row(ResultSet row, int rowNumber) throws SQLException {
        return new MatchRow(
                new MatchId(row.getObject("id", UUID.class)),
                new CompetitionId(row.getObject("competition_id", UUID.class)),
                row.getInt("round_number"),
                row.getObject("match_date", LocalDate.class),
                new Team(new ClubId(row.getObject("home_club_id", UUID.class)), row.getInt("home_team_number")),
                new Team(new ClubId(row.getObject("away_club_id", UUID.class)), row.getInt("away_team_number")));
    }

    private static BoardResult boardResult(ResultSet row, int rowNumber) throws SQLException {
        return new BoardResult(row.getInt("board"),
                player(row, "white"), player(row, "black"), GameResult.valueOf(row.getString("result")));
    }

    private static Player player(ResultSet row, String colour) throws SQLException {
        return new Player(new FfeId(row.getString(colour + "_ffe_id")), row.getString(colour + "_name"),
                Optional.ofNullable(row.getObject(colour + "_rating", Integer.class)));
    }
}
