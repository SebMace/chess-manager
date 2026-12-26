package chessmoves.chesslib;

import chessmoves.domain.BoardMove;
import chessmoves.domain.ChessRules;
import chessmoves.domain.IllegalBoardMove;
import chessmoves.domain.IllegalMove;
import chessmoves.domain.Move;
import chessmoves.domain.NoPieceReaches;
import chessmoves.domain.Position;
import chessmoves.domain.PromotionChoiceMissing;
import chessmoves.domain.SeveralPiecesReach;
import com.github.bhlangonijr.chesslib.Board;
import com.github.bhlangonijr.chesslib.Piece;
import com.github.bhlangonijr.chesslib.move.MoveConversionException;
import com.github.bhlangonijr.chesslib.move.MoveList;

import java.util.List;
import java.util.Locale;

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

    @Override
    public Move written(Position position, BoardMove move) {
        Board board = new Board();
        board.loadFromFen(position.fen());
        List<com.github.bhlangonijr.chesslib.move.Move> joining = board.legalMoves().stream()
                .filter(legal -> legal.getFrom().value().equalsIgnoreCase(move.from())
                        && legal.getTo().value().equalsIgnoreCase(move.to()))
                .toList();
        if (joining.isEmpty()) {
            throw new IllegalBoardMove(move);
        }
        return sanOf(position, chosenAmong(joining, move));
    }

    @Override
    public String onlyOriginReaching(Position position, String square) {
        Board board = new Board();
        board.loadFromFen(position.fen());
        List<String> origins = board.legalMoves().stream()
                .filter(legal -> legal.getTo().value().equalsIgnoreCase(square))
                .map(legal -> legal.getFrom().value().toLowerCase(Locale.ROOT))
                .distinct()
                .toList();
        if (origins.isEmpty()) {
            throw new NoPieceReaches(square);
        }
        if (origins.size() > 1) {
            throw new SeveralPiecesReach(square);
        }
        return origins.getFirst();
    }

    private static com.github.bhlangonijr.chesslib.move.Move chosenAmong(
            List<com.github.bhlangonijr.chesslib.move.Move> joining, BoardMove move) {
        if (joining.getFirst().getPromotion() == Piece.NONE) {
            return joining.getFirst();
        }
        return joining.stream()
                .filter(legal -> legal.getPromotion().getPieceType().name().equals(move.promotion().name()))
                .findFirst()
                .orElseThrow(() -> new PromotionChoiceMissing(move));
    }

    private static Move sanOf(Position position, com.github.bhlangonijr.chesslib.move.Move move) {
        MoveList moves = new MoveList(position.fen());
        moves.add(move);
        return new Move(moves.toSanArray()[0]);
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
