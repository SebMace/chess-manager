package chessmoves.domain;

/** The rules of chess forbid moving a piece between these squares. */
public class IllegalBoardMove extends RuntimeException {
    public IllegalBoardMove(BoardMove move) {
        super("The move from " + move.from() + " to " + move.to() + " is illegal");
    }
}
