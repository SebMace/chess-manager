package chessmoves.domain;

/** The rules of chess forbid this move in this position. */
public class IllegalMove extends RuntimeException {
    private final String numberedMove;

    public IllegalMove(Position position, Move move) {
        super("The move " + position.numbered(move) + " is illegal");
        this.numberedMove = position.numbered(move);
    }

    /** The move as a score sheet writes it, such as 2. e5. */
    public String numberedMove() {
        return numberedMove;
    }
}
