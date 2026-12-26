package chessmoves.persistence;

import chessmoves.domain.GameId;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Testcontainers
class JdbcKeptGamesTests {
    @Container
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18");

    private static JdbcClient jdbc;

    @BeforeAll
    static void migrateSchema() {
        DriverManagerDataSource dataSource =
                new DriverManagerDataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        Flyway.configure().dataSource(dataSource).load().migrate();
        jdbc = JdbcClient.create(dataSource);
    }

    @Test
    void keeps_the_pgn_of_a_game_under_its_identifier() {
        GameId id = GameId.random();
        String pgn = "[White \"Gaëlle\"]\n\n1. e4 *\n";

        new JdbcKeptGames(jdbc).keep(id, pgn);

        assertEquals(pgn, jdbc.sql("SELECT pgn FROM game WHERE id = :id")
                .param("id", id.value())
                .query(String.class)
                .single());
    }
}
