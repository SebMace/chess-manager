package chessmoves.ports;

import chessmoves.domain.OwnerId;
import chessmoves.domain.GameId;

import java.util.List;
import java.util.Optional;

/** The games kept, each as its PGN and each belonging to the player who kept it: nothing reaches them all. */
public interface KeptGames {
    void keep(OwnerId owner, GameId id, String pgn);

    List<StoredGame> keptBy(OwnerId owner);

    /** Nothing happens to a game that this player does not keep. */
    void delete(OwnerId owner, GameId id);

    /** The PGN of the game this player keeps under this identifier, if there is one. */
    Optional<String> pgnOf(OwnerId owner, GameId id);

    /** Replaces the PGN of a kept game, which keeps its identifier. */
    void rewrite(OwnerId owner, GameId id, String pgn);
}
