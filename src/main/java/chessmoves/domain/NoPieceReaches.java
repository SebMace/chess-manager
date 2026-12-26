package chessmoves.domain;

/** No piece of the side to move can go to this square. */
public class NoPieceReaches extends RuntimeException {
    public NoPieceReaches(String square) {
        super("No piece can move to " + square);
    }
}
