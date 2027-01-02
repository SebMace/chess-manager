package chessmoves.domain;

import java.util.List;

/**
 * The line a player proposes instead of a move of the game, with what they say about its moves. The move replaced is
 * named by its place among the half-moves of the game, the first one being 1.
 */
public record Variation(int insteadOfMove, List<PlayedMove> moves, Annotations annotations) {
    /** The line changes: the moves it still starts with keep what was said about them. */
    Variation goingOnWith(List<PlayedMove> line) {
        int unchanged = 0;
        while (unchanged < Math.min(moves.size(), line.size()) && moves.get(unchanged).equals(line.get(unchanged))) {
            unchanged++;
        }
        return new Variation(insteadOfMove, List.copyOf(line), annotations.ofTheFirst(unchanged));
    }

    Variation annotatedWith(Annotations told) {
        return new Variation(insteadOfMove, moves, told);
    }
}
