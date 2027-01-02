package chessmoves.chesslib;

import chessmoves.domain.GameResult;
import chessmoves.domain.Move;
import chessmoves.domain.MoveJudgement;
import chessmoves.domain.Position;
import chessmoves.domain.PositionEvaluation;
import chessmoves.ports.PgnReader;
import chessmoves.ports.RecordedGame;
import chessmoves.ports.RecordedVariation;
import chessmoves.ports.UnreadablePgn;
import com.github.bhlangonijr.chesslib.game.Game;
import com.github.bhlangonijr.chesslib.pgn.PgnHolder;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Reads a PGN with chesslib, which also drops the comments, variations and annotations of the movetext. It reads a
 * text that is not a game as a game without a movetext, and it refuses some illegal moves of pieces while reading,
 * without naming them.
 */
public class ChesslibPgnReader implements PgnReader {
    @Override
    public RecordedGame read(String pgn) {
        try {
            String readable = RestOfLineComments.withoutBracedComments(RestOfLineComments.removedFrom(pgn));
            Game game = onlyGameOf(readable);
            List<Move> moves = Arrays.stream(game.getHalfMoves().toSanArray()).map(Move::new).toList();
            return new RecordedGame(startingPositionOf(game), moves, resultOf(readable, game));
        } catch (UnreadablePgn refusal) {
            throw refusal;
        } catch (Exception unreadable) {
            throw new UnreadablePgn("The PGN cannot be read: " + unreadable.getMessage());
        }
    }

    @Override
    public List<RecordedVariation> variationsOf(String pgn) {
        return WrittenMovetext.of(pgn).variations();
    }

    @Override
    public Map<Integer, MoveJudgement> judgementsOf(String pgn) {
        return WrittenMovetext.of(pgn).judgements();
    }

    @Override
    public Map<Integer, PositionEvaluation> evaluationsOf(String pgn) {
        return WrittenMovetext.of(pgn).evaluations();
    }

    @Override
    public Map<Integer, String> commentsOf(String pgn) {
        return WrittenMovetext.of(pgn).comments();
    }

    private static Game onlyGameOf(String pgn) {
        List<Game> games = gamesOf(pgn);
        if (!games.isEmpty() && games.getFirst().getMoveText() == null) {
            games = gamesWithTheUnknownResult(pgn);
        }
        if (games.size() != 1 || games.getFirst().getMoveText() == null) {
            throw new UnreadablePgn("The PGN must tell exactly one game");
        }
        return games.getFirst();
    }

    /** chesslib closes a game at its result only: a game pasted without one gets the unknown result. */
    private static List<Game> gamesWithTheUnknownResult(String pgn) {
        try {
            return gamesOf(pgn + " *");
        } catch (Exception stillNotAGame) {
            return List.of();
        }
    }

    private static List<Game> gamesOf(String pgn) {
        PgnHolder holder = new PgnHolder();
        holder.loadPgn(pgn);
        return holder.getGame();
    }

    /** chesslib knows the result from the tag only: a game pasted without tags tells it at the end of its moves. */
    private static GameResult resultOf(String pgn, Game game) {
        String lastWord = pgn.strip().substring(pgn.strip().lastIndexOf(' ') + 1);
        lastWord = lastWord.substring(lastWord.lastIndexOf('\n') + 1);
        return switch (lastWord) {
            case "1-0" -> GameResult.WHITE_WINS;
            case "0-1" -> GameResult.BLACK_WINS;
            case "1/2-1/2" -> GameResult.DRAW;
            default -> resultTagOf(game);
        };
    }

    private static GameResult resultTagOf(Game game) {
        return switch (game.getResult()) {
            case WHITE_WON -> GameResult.WHITE_WINS;
            case BLACK_WON -> GameResult.BLACK_WINS;
            case DRAW -> GameResult.DRAW;
            case ONGOING -> GameResult.UNKNOWN;
        };
    }

    private static Position startingPositionOf(Game game) {
        return game.getFen() == null ? Position.STANDARD : new Position(game.getFen());
    }
}
