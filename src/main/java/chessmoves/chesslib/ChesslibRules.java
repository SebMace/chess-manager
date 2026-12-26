package chessmoves.chesslib;

import chessmoves.domain.ChessRules;
import chessmoves.domain.IllegalMove;
import chessmoves.domain.Move;
import chessmoves.domain.Position;
import com.github.bhlangonijr.chesslib.Board;
import com.github.bhlangonijr.chesslib.move.MoveConversionException;
import com.github.bhlangonijr.chesslib.move.MoveList;

/**
 * The rules of chess as chesslib knows them. Its SAN reader is lax about pawns (it plays e5 from the standard
 * position), so a move is played only if it is among the legal moves of the position. The reader works on a
 * board shared by the thread: with both flags false it continues from the previous call instead of from the
 * position of the list, so it is always asked to update that board.
 */
public class ChesslibRules implements ChessRules {
    @Override
    public Position positionAfter(Position position, Move move) {
        Board board = new Board();
        board.loadFromFen(position.fen());
        com.github.bhlangonijr.chesslib.move.Move decoded = decode(position, move);
        if (!board.legalMoves().contains(decoded)) {
            throw new IllegalMove(position, move);
        }
        board.doMove(decoded);
        return new Position(board.getFen());
    }

    private static com.github.bhlangonijr.chesslib.move.Move decode(Position position, Move move) {
        try {
            MoveList moves = new MoveList(position.fen());
            moves.addSanMove(move.san(), true, true);
            return moves.getLast();
        } catch (MoveConversionException unreadable) {
            throw new IllegalMove(position, move);
        }
    }
}
