package chessmoves.keepgame;

import chessmoves.domain.GameId;

/** A game once kept: its identity and the PGN that was kept. */
public record KeptGame(GameId id, String pgn) {
}
