package chessmoves.domain;

/** The rules of chess forbid this move in this position. */
public class IllegalMove extends RuntimeException {
    public IllegalMove(Position position, Move move) {
        super("The move " + position.numbered(move) + " is illegal");
    }
}
