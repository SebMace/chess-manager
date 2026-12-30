package chessmoves.domain;

import java.util.List;

/**
 * The line a player proposes instead of a move of the game. That move is named by its place among the half-moves
 * of the game, the first one being 1.
 */
public record Variation(int insteadOfMove, List<PlayedMove> moves) {
}
