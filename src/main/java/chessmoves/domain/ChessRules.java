package chessmoves.domain;

/** The rules of chess, which decide what a move does to a position. */
public interface ChessRules {
    Position positionAfter(Position position, Move move);

    /** How a score sheet writes the move made on the board in this position. */
    Move written(Position position, BoardMove move);

    /** The square of the only piece that can go to this one. */
    String onlyOriginReaching(Position position, String square);
}
