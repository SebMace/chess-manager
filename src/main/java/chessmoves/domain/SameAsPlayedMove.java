package chessmoves.domain;

/** A proposed line starts with another move than the one played. */
public class SameAsPlayedMove extends RuntimeException {
    private final String numberedMove;

    public SameAsPlayedMove(Position position, Move move) {
        super("The move " + position.numbered(move) + " is the one played");
        this.numberedMove = position.numbered(move);
    }

    /** The move as a score sheet writes it, such as 2. Nf3. */
    public String numberedMove() {
        return numberedMove;
    }
}
