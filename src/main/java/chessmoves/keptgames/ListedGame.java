package chessmoves.keptgames;

import chessmoves.domain.GameId;
import chessmoves.domain.GameResult;
import chessmoves.domain.Players;

/** A kept game as the player finds it in the list, with the PGN that replays it. */
public record ListedGame(GameId id, Players players, GameResult result, String pgn) {
}
