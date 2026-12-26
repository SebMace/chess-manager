package chessmoves.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;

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

    public void playOnBoard(BoardMove move, ChessRules rules) {
        play(rules.written(currentPosition(), move), rules);
    }

    /** Plays the move of the only piece that can go to the square the player chose. */
    public void playOnlyMoveTo(String square, BoardMove.Promotion promotion, ChessRules rules) {
        String origin = rules.onlyOriginReaching(currentPosition(), square);
        playOnBoard(new BoardMove(origin, square, promotion), rules);
    }

    /**
     * The game as a complete PGN: the seven mandatory tags, then the moves closed by the result. The tags the
     * player is not asked for are unknown.
     */
    public String pgn(Players players, GameResult result) {
        return """
                [Event "?"]
                [Site "?"]
                [Date "????.??.??"]
                [Round "?"]
                [White "%s"]
                [Black "%s"]
                [Result "%s"]

                %s
                """.formatted(tagValue(players.white()), tagValue(players.black()), result.written(),
                movetext(result));
    }

    /** A score sheet numbers each move of white; black's answer follows without repeating the number. */
    private String movetext(GameResult result) {
        StringJoiner movetext = new StringJoiner(" ");
        Position before = startingPosition;
        for (PlayedMove played : playedMoves) {
            movetext.add(before.whiteToMove() || before == startingPosition
                    ? before.numbered(played.move())
                    : played.move().san());
            before = played.position();
        }
        return movetext.add(result.written()).toString();
    }

    private static String tagValue(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private Position currentPosition() {
        return playedMoves.isEmpty() ? startingPosition : playedMoves.getLast().position();
    }
}
