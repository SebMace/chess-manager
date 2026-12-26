package chessmoves.domain;

import java.util.ArrayList;
import java.util.List;

/** A game: the position it starts from and the moves played since. */
public final class Game {
    private final Position startingPosition;
    private final List<PlayedMove> playedMoves = new ArrayList<>();

    private Game(Position startingPosition) {
        this.startingPosition = startingPosition;
    }

    public static Game startingFrom(Position startingPosition) {
        return new Game(startingPosition);
    }

    public Position startingPosition() {
        return startingPosition;
    }

    public List<PlayedMove> playedMoves() {
        return List.copyOf(playedMoves);
    }

    public void play(Move move, ChessRules rules) {
        playedMoves.add(new PlayedMove(move, rules.positionAfter(currentPosition(), move)));
    }

    private Position currentPosition() {
        return playedMoves.isEmpty() ? startingPosition : playedMoves.getLast().position();
    }
}
