package chessmoves.ports;

import chessmoves.domain.GameId;

/** A game as it is kept: its identity and its PGN. */
public record StoredGame(GameId id, String pgn) {
}
