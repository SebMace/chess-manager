package chessmoves.ports;

import chessmoves.domain.GameId;

import java.util.List;
import java.util.Optional;

/** The games kept, each as its PGN. */
public interface KeptGames {
    void keep(GameId id, String pgn);

    List<StoredGame> all();

    void delete(GameId id);

    /** The PGN of the game kept under this identifier, if there is one. */
    Optional<String> pgnOf(GameId id);

    /** Replaces the PGN of a kept game, which keeps its identifier. */
    void rewrite(GameId id, String pgn);
}
