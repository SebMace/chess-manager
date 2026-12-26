package chessmoves.domain;

/** More than one piece can go to this square: the player has to say which one. */
public class SeveralPiecesReach extends RuntimeException {
    public SeveralPiecesReach(String square) {
        super("Several pieces can move to " + square);
    }
}
