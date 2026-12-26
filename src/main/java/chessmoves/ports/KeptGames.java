package chessmoves.ports;

import chessmoves.domain.GameId;

/** The games kept, each as its PGN. */
public interface KeptGames {
    void keep(GameId id, String pgn);
}
