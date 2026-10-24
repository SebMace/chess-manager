package competition.persistence;

import competition.domain.BoardResult;
import competition.domain.ClubId;
import competition.domain.Competition;
import competition.domain.CompetitionId;
import competition.domain.FfeId;
import competition.domain.GameResult;
import competition.domain.League;
import competition.domain.Match;
import competition.domain.MatchId;
import competition.domain.Player;
import competition.domain.Season;
import competition.domain.Team;
import competition.ports.MatchRepository;
import competition.ports.MatchRepositoryContract;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import javax.sql.DataSource;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Testcontainers
class JdbcMatchRepositoryTests extends MatchRepositoryContract {
    @Container
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18");

    private static DataSource dataSource;

    @BeforeAll
    static void migrateSchema() {
        dataSource = new DriverManagerDataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        Flyway.configure().dataSource(dataSource).load().migrate();
    }

    @Override
    protected MatchRepository matches() {
        return new JdbcMatchRepository(JdbcClient.create(dataSource),
                new TransactionTemplate(new DataSourceTransactionManager(dataSource)));
    }

    @Override
    protected void theCompetitionExists(CompetitionId competition) {
        new JdbcCompetitionRepository(JdbcClient.create(dataSource),
                new TransactionTemplate(new DataSourceTransactionManager(dataSource)))
                .save(new Competition(competition, "Nationale 4", new League("Centre-Val de Loire"),
                        new Season(2026, 2027), 6));
    }

    @Test
    void should_not_save_a_match_whose_results_cannot_all_be_saved() {
        MatchRepository matches = matches();
        MatchId id = new MatchId(new UUID(2, 10));
        CompetitionId competition = new CompetitionId(new UUID(0, 44));
        theCompetitionExists(competition);
        BoardResult board = new BoardResult(1, new Player(new FfeId("DEMOJ103"), "Bastien Durand", Optional.of(2092)),
                new Player(new FfeId("DEMOJ509"), "Hugo Moreau", Optional.of(2313)), GameResult.BLACK_WINS);
        // The same board twice breaks the primary key of the boards, after the match itself was inserted.
        Match match = Match.reconstitute(id, competition, 1, LocalDate.of(2026, 10, 11),
                new Team(new ClubId(new UUID(1, 1)), 1), new Team(new ClubId(new UUID(1, 5)), 1),
                List.of(board, board));

        assertThrows(DuplicateKeyException.class, () -> matches.save(match));

        assertEquals(Optional.empty(), matches.find(id));
    }
}
