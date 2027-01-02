package chessmoves.persistence;

import java.util.UUID;
import chessmoves.domain.OwnerId;
import chessmoves.domain.GameId;
import chessmoves.ports.StoredGame;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Testcontainers
class JdbcKeptGamesTests {
    private static final OwnerId PLAYER = new OwnerId(new UUID(0, 7));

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

        new JdbcKeptGames(jdbc).keep(PLAYER, id, pgn);

        assertEquals(pgn, jdbc.sql("SELECT pgn FROM game WHERE id = :id")
                .param("id", id.value())
                .query(String.class)
                .single());
    }

    @Test
    void reads_a_kept_game_and_writes_it_anew_under_the_same_identifier() {
        JdbcKeptGames keptGames = new JdbcKeptGames(jdbc);
        GameId id = GameId.random();
        keptGames.keep(PLAYER, id, "1. e4 *");

        keptGames.rewrite(PLAYER, id, "1. e4 (1. d4) *");

        assertEquals(Optional.of("1. e4 (1. d4) *"), keptGames.pgnOf(PLAYER, id));
        assertEquals(Optional.empty(), keptGames.pgnOf(PLAYER, GameId.random()));
    }

    @Test
    void gives_back_the_games_kept_and_forgets_the_deleted_one() {
        JdbcKeptGames keptGames = new JdbcKeptGames(jdbc);
        jdbc.sql("DELETE FROM game").update();
        GameId deleted = GameId.random();
        GameId remaining = GameId.random();
        keptGames.keep(PLAYER, deleted, "deleted");
        keptGames.keep(PLAYER, remaining, "remaining");

        keptGames.delete(PLAYER, deleted);

        assertEquals(List.of(new StoredGame(remaining, "remaining")), keptGames.keptBy(PLAYER));
    }

    @Test
    void a_game_is_reached_by_its_owner_only() {
        JdbcKeptGames keptGames = new JdbcKeptGames(jdbc);
        OwnerId other = new OwnerId(new UUID(0, 8));
        GameId id = GameId.random();
        keptGames.keep(PLAYER, id, "mine");

        keptGames.rewrite(other, id, "not mine");
        keptGames.delete(other, id);

        assertEquals(Optional.empty(), keptGames.pgnOf(other, id));
        assertEquals(List.of(), keptGames.keptBy(other));
        assertEquals(Optional.of("mine"), keptGames.pgnOf(PLAYER, id));
    }

}
