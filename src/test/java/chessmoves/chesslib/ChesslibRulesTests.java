package chessmoves.chesslib;

import chessmoves.domain.ChessRules;
import chessmoves.domain.IllegalMove;
import chessmoves.domain.Move;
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
}
