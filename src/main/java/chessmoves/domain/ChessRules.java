package chessmoves.domain;

/** The rules of chess, which decide what a move does to a position. */
public interface ChessRules {
    Position positionAfter(Position position, Move move);
}
