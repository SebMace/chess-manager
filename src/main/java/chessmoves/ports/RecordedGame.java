package chessmoves.ports;

import chessmoves.domain.GameResult;
import chessmoves.domain.Move;
import chessmoves.domain.Position;

import java.util.List;

/** A game as it was written down: the position it starts from, its moves and its result, the moves not yet checked against the rules. */
public record RecordedGame(Position startingPosition, List<Move> moves, GameResult result) {
}
