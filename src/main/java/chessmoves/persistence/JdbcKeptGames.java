package chessmoves.persistence;

import chessmoves.domain.GameId;
import chessmoves.ports.KeptGames;
import chessmoves.ports.StoredGame;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.List;
import java.util.UUID;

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

    @Override
    public List<StoredGame> all() {
        return jdbc.sql("SELECT id, pgn FROM game")
                .query((row, index) -> new StoredGame(new GameId(row.getObject("id", UUID.class)), row.getString("pgn")))
                .list();
    }

    @Override
    public void delete(GameId id) {
        jdbc.sql("DELETE FROM game WHERE id = :id")
                .param("id", id.value())
                .update();
    }
}
