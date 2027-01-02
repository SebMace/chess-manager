package chessmoves.domain;

/**
 * Names a move of a variation: the variation stands instead of a half-move of the game, and the move is one of its
 * own half-moves. Both are counted from 1.
 */
public record VariationStep(int insteadOfMove, int step) {
}
