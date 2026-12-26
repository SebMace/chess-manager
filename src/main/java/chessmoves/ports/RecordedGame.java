package chessmoves.ports;

import chessmoves.domain.Move;
import chessmoves.domain.Position;

import java.util.List;

/** A game as it was written down: the position it starts from and its moves, not yet checked against the rules. */
public record RecordedGame(Position startingPosition, List<Move> moves) {
}
