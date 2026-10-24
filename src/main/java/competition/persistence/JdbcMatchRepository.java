package competition.persistence;

import competition.domain.ClubId;
import competition.domain.CompetitionId;
import competition.domain.Match;
import competition.domain.MatchId;
import competition.domain.Team;
import competition.ports.MatchRepository;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class JdbcMatchRepository implements MatchRepository {
    private final JdbcClient jdbc;

    public JdbcMatchRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Match> find(MatchId matchId) {
        return jdbc.sql("""
                        SELECT id, competition_id, round_number, match_date, home_club_id, home_team_number,
                               away_club_id, away_team_number
                        FROM competition_match WHERE id = :id""")
                .param("id", matchId.matchId())
                .query(JdbcMatchRepository::match)
                .optional();
    }

    @Override
    public List<Match> inCompetition(CompetitionId competition) {
        return jdbc.sql("""
                        SELECT id, competition_id, round_number, match_date, home_club_id, home_team_number,
                               away_club_id, away_team_number
                        FROM competition_match WHERE competition_id = :competition""")
                .param("competition", competition.competitionId())
                .query(JdbcMatchRepository::match)
                .list();
    }

    @Override
    public void save(Match match) {
        jdbc.sql("""
                        INSERT INTO competition_match (id, competition_id, round_number, match_date, home_club_id,
                                                       home_team_number, away_club_id, away_team_number)
                        VALUES (:id, :competition, :round, :date, :homeClub, :homeNumber, :awayClub, :awayNumber)""")
                .param("id", match.id().matchId())
                .param("competition", match.competition().competitionId())
                .param("round", match.round())
                .param("date", match.date())
                .param("homeClub", match.home().club().clubId())
                .param("homeNumber", match.home().number())
                .param("awayClub", match.away().club().clubId())
                .param("awayNumber", match.away().number())
                .update();
    }

    private static Match match(ResultSet row, int rowNumber) throws SQLException {
        return new Match(
                new MatchId(row.getObject("id", UUID.class)),
                new CompetitionId(row.getObject("competition_id", UUID.class)),
                row.getInt("round_number"),
                row.getObject("match_date", LocalDate.class),
                new Team(new ClubId(row.getObject("home_club_id", UUID.class)), row.getInt("home_team_number")),
                new Team(new ClubId(row.getObject("away_club_id", UUID.class)), row.getInt("away_team_number")));
    }
}
