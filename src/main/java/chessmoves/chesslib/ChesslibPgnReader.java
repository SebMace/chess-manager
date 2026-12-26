package chessmoves.chesslib;

import chessmoves.domain.Move;
import chessmoves.domain.Position;
import chessmoves.ports.PgnReader;
import chessmoves.ports.RecordedGame;
import chessmoves.ports.UnreadablePgn;
import com.github.bhlangonijr.chesslib.game.Game;
import com.github.bhlangonijr.chesslib.pgn.PgnHolder;

import java.util.Arrays;
import java.util.List;

/**
 * Reads a PGN with chesslib, which also drops the comments, variations and annotations of the movetext. It reads a
 * text that is not a game as a game without a movetext, and it refuses some illegal moves of pieces while reading,
 * without naming them.
 */
public class ChesslibPgnReader implements PgnReader {
    @Override
    public RecordedGame read(String pgn) {
        try {
            Game game = onlyGameOf(pgn);
            List<Move> moves = Arrays.stream(game.getHalfMoves().toSanArray()).map(Move::new).toList();
            return new RecordedGame(startingPositionOf(game), moves);
        } catch (UnreadablePgn refusal) {
            throw refusal;
        } catch (Exception unreadable) {
            throw new UnreadablePgn("The PGN cannot be read: " + unreadable.getMessage());
        }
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

    private static Position startingPositionOf(Game game) {
        return game.getFen() == null ? Position.STANDARD : new Position(game.getFen());
    }
}
