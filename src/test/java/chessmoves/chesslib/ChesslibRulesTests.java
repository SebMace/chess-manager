package chessmoves.chesslib;

import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.ParameterizedTest;
import chessmoves.domain.BoardMove;
import chessmoves.domain.ChessRules;
import chessmoves.domain.IllegalBoardMove;
import chessmoves.domain.PromotionChoiceMissing;
import chessmoves.domain.IllegalMove;
import chessmoves.domain.Move;
import chessmoves.domain.NoPieceReaches;
import chessmoves.domain.SeveralPiecesReach;
import chessmoves.domain.Position;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ChesslibRulesTests {
    private final ChessRules rules = new ChesslibRules();

    @Test
    void should_give_the_position_after_a_move() {
        Position afterNf3 = rules.positionAfter(Position.STANDARD, new Move("Nf3"));

        assertEquals(new Position("rnbqkbnr/pppppppp/8/8/8/5N2/PPPPPPPP/RNBQKB1R b KQkq - 1 1"), afterNf3);
    }

    @Test
    void should_give_the_same_answer_every_time_it_is_asked_the_same_question() {
        Position afterFirstAsking = rules.positionAfter(Position.STANDARD, new Move("Nf3"));

        assertEquals(afterFirstAsking, rules.positionAfter(Position.STANDARD, new Move("Nf3")));
    }

    @Test
    void should_refuse_a_move_the_rules_forbid() {
        IllegalMove refusal = assertThrows(IllegalMove.class,
                () -> rules.positionAfter(Position.STANDARD, new Move("e5")));

        assertEquals("The move 1. e5 is illegal", refusal.getMessage());
    }

    @Test
    void should_record_the_en_passant_square_after_a_double_pawn_push_even_when_no_pawn_can_capture() {
        Position afterE4 = rules.positionAfter(Position.STANDARD, new Move("e4"));

        assertEquals(new Position("rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1"), afterE4);
    }

    @Test
    void should_castle() {
        Position beforeCastling = new Position("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1");

        assertEquals(new Position("r3k2r/8/8/8/8/8/8/R4RK1 b kq - 1 1"),
                rules.positionAfter(beforeCastling, new Move("O-O")));
    }

    @Test
    void should_capture_en_passant() {
        Position beforeCapture = new Position("rnbqkbnr/ppppp1pp/8/4Pp2/8/8/PPPP1PPP/RNBQKBNR w KQkq f6 0 3");

        assertEquals(new Position("rnbqkbnr/ppppp1pp/5P2/8/8/8/PPPP1PPP/RNBQKBNR b KQkq - 0 3"),
                rules.positionAfter(beforeCapture, new Move("exf6")));
    }

    @Test
    void should_promote_a_pawn() {
        Position beforePromotion = new Position("8/P6k/8/8/8/8/8/K7 w - - 0 1");

        assertEquals(new Position("Q7/7k/8/8/8/8/8/K7 b - - 0 1"),
                rules.positionAfter(beforePromotion, new Move("a8=Q")));
    }

    @Test
    void should_read_a_move_that_gives_checkmate() {
        Position beforeMate = new Position("r1bqkb1r/pppp1ppp/2n2n2/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR w KQkq - 4 4");

        assertEquals(new Position("r1bqkb1r/pppp1Qpp/2n2n2/4p3/2B1P3/8/PPPP1PPP/RNB1K1NR b KQkq - 0 4"),
                rules.positionAfter(beforeMate, new Move("Qxf7#")));
    }

    @Test
    void should_refuse_a_notation_that_names_no_move() {
        IllegalMove refusal = assertThrows(IllegalMove.class,
                () -> rules.positionAfter(Position.STANDARD, new Move("Qz9")));

        assertEquals("The move 1. Qz9 is illegal", refusal.getMessage());
    }

    @Test
    void should_write_the_move_made_on_the_board() {
        assertEquals(new Move("Nf3"), rules.written(Position.STANDARD, onBoard("g1", "f3")));
    }

    @Test
    void should_refuse_squares_that_no_legal_move_joins() {
        IllegalBoardMove refusal = assertThrows(IllegalBoardMove.class,
                () -> rules.written(Position.STANDARD, onBoard("e2", "e5")));

        assertEquals("The move from e2 to e5 is illegal", refusal.getMessage());
    }

    @Test
    void should_say_which_knight_moves_when_two_can_reach_the_square() {
        Position twoKnights = new Position("k7/8/8/8/8/8/8/1N2KN2 w - - 0 1");

        assertEquals(new Move("Nbd2"), rules.written(twoKnights, onBoard("b1", "d2")));
    }

    @Test
    void should_write_castling_when_the_king_moves_two_squares() {
        Position beforeCastling = new Position("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1");

        assertEquals(new Move("O-O"), rules.written(beforeCastling, onBoard("e1", "g1")));
    }

    @Test
    void should_mark_a_move_that_gives_checkmate() {
        Position beforeMate = new Position("r1bqkb1r/pppp1ppp/2n2n2/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR w KQkq - 4 4");

        assertEquals(new Move("Qxf7#"), rules.written(beforeMate, onBoard("h5", "f7")));
    }

    @Test
    void should_ask_which_piece_a_pawn_becomes() {
        Position beforePromotion = new Position("8/P6k/8/8/8/8/8/K7 w - - 0 1");

        assertThrows(PromotionChoiceMissing.class, () -> rules.written(beforePromotion, onBoard("a7", "a8")));
    }

    @Test
    void should_write_the_piece_a_pawn_becomes() {
        Position beforePromotion = new Position("8/P6k/8/8/8/8/8/K7 w - - 0 1");

        assertEquals(new Move("a8=N"),
                rules.written(beforePromotion, new BoardMove("a7", "a8", BoardMove.Promotion.KNIGHT)));
    }

    @Test
    void should_find_the_only_piece_that_reaches_a_square() {
        Position afterC4C5 = new Position("rnbqkbnr/pp1ppppp/8/2p5/2P5/8/PP1PPPPP/RNBQKBNR w KQkq c6 0 2");

        assertEquals("b1", rules.onlyOriginReaching(afterC4C5, "c3"));
    }

    @Test
    void should_not_choose_between_two_pieces_that_reach_a_square() {
        assertThrows(SeveralPiecesReach.class, () -> rules.onlyOriginReaching(Position.STANDARD, "c3"));
    }

    @Test
    void should_say_that_no_piece_reaches_a_square() {
        assertThrows(NoPieceReaches.class, () -> rules.onlyOriginReaching(Position.STANDARD, "e5"));
    }

    @Test
    void should_count_the_promotions_of_one_pawn_as_one_piece() {
        Position beforePromotion = new Position("8/P6k/8/8/8/8/8/K7 w - - 0 1");

        assertEquals("a7", rules.onlyOriginReaching(beforePromotion, "a8"));
    }

    private static BoardMove onBoard(String from, String to) {
        return new BoardMove(from, to, BoardMove.Promotion.NONE);
    }

    @ParameterizedTest
    @CsvSource({
            "r1bqk1nr/pppp1ppp/2n5/2b1p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4, g1, e1",
            "r1bqk2r/pppp1ppp/2n2n2/2b1p3/2B1P3/3P1N2/PPP2PPP/RNBQK2R b KQkq - 0 5, g8, e8",
            "r3k2r/pppq1ppp/2n5/8/8/2N5/PPPQ1PPP/R3K2R w KQkq - 0 1, c1, e1",
            "r3k2r/pppq1ppp/2n5/8/8/2N5/PPPQ1PPP/R3K2R b KQkq - 0 1, c8, e8"
    })
    void takes_the_square_the_king_castles_to_as_castling_though_other_pieces_reach_it(
            String fen, String square, String king) {
        assertEquals(king, new ChesslibRules().onlyOriginReaching(new Position(fen), square));
    }
}
