package chessmoves.domain;

/** A move of a game with the position it led to. */
public record PlayedMove(Move move, Position position) {
}
