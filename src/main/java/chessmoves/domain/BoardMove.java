package chessmoves.domain;

/** A move as a player makes it on a board: the square left, the square reached and the piece a pawn becomes. */
public record BoardMove(String from, String to, Promotion promotion) {
    public enum Promotion {
        NONE, QUEEN, ROOK, BISHOP, KNIGHT
    }
}
