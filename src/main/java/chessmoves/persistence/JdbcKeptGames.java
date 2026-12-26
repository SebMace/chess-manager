package chessmoves.persistence;

import chessmoves.domain.GameId;
import chessmoves.ports.KeptGames;
import org.springframework.jdbc.core.simple.JdbcClient;

public class JdbcKeptGames implements KeptGames {
    private final JdbcClient jdbc;

    public JdbcKeptGames(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void keep(GameId id, String pgn) {
        jdbc.sql("INSERT INTO game (id, pgn) VALUES (:id, :pgn)")
                .param("id", id.value())
                .param("pgn", pgn)
                .update();
    }
}
