package chessmoves.replaygame;

import chessmoves.domain.Game;
import chessmoves.domain.GameResult;

/** A game replayed, with the result that its PGN tells. */
public record ReplayedGame(Game game, GameResult result) {
}
