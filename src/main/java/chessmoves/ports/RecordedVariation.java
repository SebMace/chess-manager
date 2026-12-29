package chessmoves.ports;

import chessmoves.domain.Move;

import java.util.List;

/**
 * A line written as an alternative to a half-move of a game, the first half-move being 1; its moves not yet
 * checked against the rules.
 */
public record RecordedVariation(int insteadOfMove, List<Move> moves) {
}
