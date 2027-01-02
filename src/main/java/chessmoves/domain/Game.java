package chessmoves.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.SortedMap;
import java.util.StringJoiner;
import java.util.TreeMap;

/** A game: the position it starts from and the moves played since. */
public final class Game {
    private final Position startingPosition;
    private final List<PlayedMove> playedMoves = new ArrayList<>();
    private final SortedMap<Integer, Variation> variations = new TreeMap<>();

    private final Map<Integer, MoveJudgement> judgements = new TreeMap<>();

    private final Map<Integer, String> comments = new TreeMap<>();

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

    /**
     * Proposes a line instead of a move of the game, in place of the one proposed before for that move. A line
     * without a move withdraws the proposal.
     */
    public void propose(List<Move> line, int insteadOfMove, ChessRules rules) {
        requirePlayed(insteadOfMove);
        if (line.isEmpty()) {
            variations.remove(insteadOfMove);
            return;
        }
        Position position = positionBefore(insteadOfMove);
        if (line.getFirst().equals(playedMoves.get(insteadOfMove - 1).move())) {
            throw new SameAsPlayedMove(position, line.getFirst());
        }
        List<PlayedMove> proposed = new ArrayList<>();
        for (Move move : line) {
            position = rules.positionAfter(position, move);
            proposed.add(new PlayedMove(move, position));
        }
        variations.put(insteadOfMove, new Variation(insteadOfMove, List.copyOf(proposed)));
    }

    public List<Variation> variations() {
        return List.copyOf(variations.values());
    }

    /** Judges a move of the game, in place of the judgement given before on that move. */
    public void judge(int move, MoveJudgement judgement) {
        requirePlayed(move);
        judgements.put(move, judgement);
    }

    public void withdrawJudgement(int move) {
        requirePlayed(move);
        judgements.remove(move);
    }

    public Map<Integer, MoveJudgement> judgements() {
        return Map.copyOf(judgements);
    }

    /**
     * Comments a move of the game, in place of the comment made before on that move. A PGN tells it on one line. A
     * blank comment withdraws the one made.
     */
    public void comment(int move, String comment) {
        requirePlayed(move);
        String written = comment.strip().replaceAll("\\s+", " ");
        if (written.contains("}")) {
            throw new UnwritableComment();
        }
        if (written.isEmpty()) {
            comments.remove(move);
        } else {
            comments.put(move, written);
        }
    }

    public Map<Integer, String> comments() {
        return Map.copyOf(comments);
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
     * The game as a complete PGN: the seven mandatory tags, then the moves, with their judgements,
     * their comments and the lines proposed, closed by the result. The tags the
     * player is not asked for are unknown. A checkmate decides the result, whatever is told.
     */
    public String pgn(Players players, GameResult told) {
        GameResult result = winnerByCheckmate().orElse(told);
        return """
                [Event "?"]
                [Site "?"]
                [Date "????.??.??"]
                [Round "?"]
                [White "%s"]
                [Black "%s"]
                [Result "%s"]
                %s
                %s
                """.formatted(Pgn.tagValue(players.white()), Pgn.tagValue(players.black()), result.written(),
                ratingTag("WhiteElo", players.whiteElo()) + ratingTag("BlackElo", players.blackElo()),
                movetext(result));
    }

    private static String ratingTag(String name, OptionalInt rating) {
        return rating.isPresent() ? "[%s \"%d\"]\n".formatted(name, rating.getAsInt()) : "";
    }

    /** The notation of a move that checkmates ends with #; the side then to move is the one mated. */
    private Optional<GameResult> winnerByCheckmate() {
        if (playedMoves.isEmpty() || !playedMoves.getLast().move().san().endsWith("#")) {
            return Optional.empty();
        }
        return Optional.of(currentPosition().whiteToMove() ? GameResult.BLACK_WINS : GameResult.WHITE_WINS);
    }

    private String movetext(GameResult result) {
        String moves = line(startingPosition, playedMoves, variations, judgements, comments);
        return moves.isEmpty() ? result.written() : moves + " " + result.written();
    }

    /**
     * A score sheet numbers each move of white; black's answer follows without repeating the number, unless a
     * proposed line or a comment came between. Each proposed line stands in parentheses after the move it replaces.
     */
    private static String line(Position from, List<PlayedMove> moves, Map<Integer, Variation> proposals,
            Map<Integer, MoveJudgement> judged, Map<Integer, String> commented) {
        StringJoiner line = new StringJoiner(" ");
        Position before = from;
        boolean numberNext = true;
        for (int index = 0; index < moves.size(); index++) {
            PlayedMove played = moves.get(index);
            line.add(numberNext || before.whiteToMove() ? before.numbered(played.move()) : played.move().san());
            MoveJudgement judgement = judged.get(index + 1);
            if (judgement != null) {
                line.add(judgement.written());
            }
            String comment = commented.get(index + 1);
            if (comment != null) {
                line.add("{" + comment + "}");
            }
            Variation proposal = proposals.get(index + 1);
            if (proposal != null) {
                line.add("(" + line(before, proposal.moves(), Map.of(), Map.of(), Map.of()) + ")");
            }
            numberNext = proposal != null || comment != null;
            before = played.position();
        }
        return line.toString();
    }

    private void requirePlayed(int move) {
        if (move < 1 || move > playedMoves.size()) {
            throw new IllegalArgumentException("The game has no half-move " + move);
        }
    }

    private Position positionBefore(int move) {
        return move == 1 ? startingPosition : playedMoves.get(move - 2).position();
    }

    private Position currentPosition() {
        return playedMoves.isEmpty() ? startingPosition : playedMoves.getLast().position();
    }
}
