package chessmoves.ports;

import chessmoves.domain.GameId;

import java.util.List;

/** The games kept, each as its PGN. */
public interface KeptGames {
    void keep(GameId id, String pgn);

    List<StoredGame> all();

    void delete(GameId id);
}
