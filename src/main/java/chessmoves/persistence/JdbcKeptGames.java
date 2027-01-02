package chessmoves.persistence;

import chessmoves.domain.OwnerId;
import chessmoves.domain.GameId;
import chessmoves.ports.KeptGames;
import chessmoves.ports.StoredGame;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class JdbcKeptGames implements KeptGames {
    private final JdbcClient jdbc;

    public JdbcKeptGames(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void keep(OwnerId owner, GameId id, String pgn) {
        jdbc.sql("INSERT INTO game (id, owner_id, pgn) VALUES (:id, :owner, :pgn)")
                .param("id", id.value())
                .param("owner", owner.value())
                .param("pgn", pgn)
                .update();
    }

    @Override
    public List<StoredGame> keptBy(OwnerId owner) {
        return jdbc.sql("SELECT id, pgn FROM game WHERE owner_id = :owner")
                .param("owner", owner.value())
                .query((row, index) -> new StoredGame(new GameId(row.getObject("id", UUID.class)), row.getString("pgn")))
                .list();
    }

    @Override
    public Optional<String> pgnOf(OwnerId owner, GameId id) {
        return jdbc.sql("SELECT pgn FROM game WHERE id = :id AND owner_id = :owner")
                .param("id", id.value())
                .param("owner", owner.value())
                .query(String.class)
                .optional();
    }

    @Override
    public void rewrite(OwnerId owner, GameId id, String pgn) {
        jdbc.sql("UPDATE game SET pgn = :pgn WHERE id = :id AND owner_id = :owner")
                .param("id", id.value())
                .param("owner", owner.value())
                .param("pgn", pgn)
                .update();
    }

    @Override
    public void delete(OwnerId owner, GameId id) {
        jdbc.sql("DELETE FROM game WHERE id = :id AND owner_id = :owner")
                .param("id", id.value())
                .param("owner", owner.value())
                .update();
    }
}
