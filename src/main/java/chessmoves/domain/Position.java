package chessmoves.domain;

/** A chess position written in FEN: the pieces, the side to move and what remains of the castling and en passant rights. */
public record Position(String fen) {
    public static final Position STANDARD = new Position("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1");

    private static final int SIDE_TO_MOVE = 1;
    private static final int FULLMOVE_NUMBER = 5;

    /** The move as a score sheet writes it from this position: 1. Nf3 for white, 1... Nf6 for black. */
    public String numbered(Move move) {
        String dots = whiteToMove() ? "." : "...";
        return fen.split(" ")[FULLMOVE_NUMBER] + dots + " " + move.san();
    }

    boolean whiteToMove() {
        return fen.split(" ")[SIDE_TO_MOVE].equals("w");
    }
}
