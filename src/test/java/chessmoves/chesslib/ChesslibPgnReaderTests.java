package chessmoves.chesslib;

import chessmoves.domain.Annotations;
import chessmoves.domain.GameResult;
import chessmoves.domain.Move;
import chessmoves.domain.Position;
import chessmoves.ports.PgnReader;
import chessmoves.ports.RecordedGame;
import chessmoves.ports.RecordedVariation;
import chessmoves.ports.UnreadablePgn;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ChesslibPgnReaderTests {
    private final PgnReader reader = new ChesslibPgnReader();

    @Test
    void should_read_a_game_without_any_move_from_the_standard_position() {
        RecordedGame game = reader.read("*");

        assertEquals(new RecordedGame(Position.STANDARD, List.of(), GameResult.UNKNOWN), game);
    }

    @Test
    void should_read_the_moves_in_the_order_they_were_played() {
        RecordedGame game = reader.read("1. Nf3 Nf6 *");

        assertEquals(new RecordedGame(Position.STANDARD, List.of(new Move("Nf3"), new Move("Nf6")), GameResult.UNKNOWN), game);
    }

    @Test
    void should_start_from_the_position_that_the_tags_give() {
        RecordedGame game = reader.read("""
                [SetUp "1"]
                [FEN "8/P6k/8/8/8/8/8/K7 w - - 0 1"]

                1. a8=Q *""");

        assertEquals(new RecordedGame(new Position("8/P6k/8/8/8/8/8/K7 w - - 0 1"), List.of(new Move("a8=Q")), GameResult.UNKNOWN), game);
    }

    @Test
    void should_keep_only_the_moves_of_the_main_line() {
        RecordedGame game = reader.read("""
                [Event "Casual"]
                [Result "*"]

                1. e4 {a comment} e5 $1 2. Nf3! Nc6?! (2... Nf6 3. Nxe5) 3. Bb5 *""");

        assertEquals(List.of("e4", "e5", "Nf3", "Nc6", "Bb5"), game.moves().stream().map(Move::san).toList());
    }

    @Test
    void should_read_the_moves_written_after_a_rest_of_line_comment() {
        RecordedGame game = reader.read("""
                [Event "Casual"]

                1. e4 e5 ; a remark
                2. Nf3 1-0""");

        assertEquals(List.of(new Move("e4"), new Move("e5"), new Move("Nf3")), game.moves());
    }

    @Test
    void should_not_take_a_semicolon_inside_a_braced_comment_for_a_rest_of_line_comment() {
        RecordedGame game = reader.read("1. e4 {solid; classical} e5 2. Nf3 *");

        assertEquals(List.of(new Move("e4"), new Move("e5"), new Move("Nf3")), game.moves());
    }

    @Test
    void should_not_take_a_semicolon_inside_a_tag_value_for_a_rest_of_line_comment() {
        RecordedGame game = reader.read("""
                [Event "Casual; round 1"]
                [Result "1-0"]

                1. e4 e5""");

        assertEquals(new RecordedGame(Position.STANDARD, List.of(new Move("e4"), new Move("e5")), GameResult.WHITE_WINS), game);
    }

    @Test
    void should_read_the_result_written_before_a_rest_of_line_comment() {
        RecordedGame game = reader.read("1. e4 e5 1-0 ; a remark");

        assertEquals(GameResult.WHITE_WINS, game.result());
    }

    @Test
    void should_not_take_the_parentheses_of_a_rest_of_line_comment_for_a_proposed_line() {
        String pgn = "1. e4 ; a remark (not a line\n1... e5 (1... c5) *";

        assertEquals(List.of(new RecordedVariation(2, List.of(new Move("c5")), Annotations.NONE)), reader.variationsOf(pgn));
    }

    @Test
    void should_read_each_line_proposed_with_the_half_move_it_replaces() {
        String pgn = "1. e4 e5 2. Nf3 (2. Bc4) 2... Nc6 (2... d6 3. d4) 1-0";

        assertEquals(List.of(new RecordedVariation(3, List.of(new Move("Bc4")), Annotations.NONE),
                new RecordedVariation(4, List.of(new Move("d6"), new Move("d4")), Annotations.NONE)), reader.variationsOf(pgn));
    }

    @Test
    void should_not_count_the_judgement_of_a_move_as_a_move() {
        String pgn = "1. e4 $1 e5 (1... c5) 2. Nf3 1-0";

        assertEquals(List.of(new RecordedVariation(2, List.of(new Move("c5")), Annotations.NONE)), reader.variationsOf(pgn));
    }

    @Test
    void should_not_take_the_parentheses_of_a_player_name_for_a_proposed_line() {
        String pgn = "[White \"Bernard (Montargis)\"]\n[Black \"Hugo \\\"(\\\" Dubois\"]\n\n1. e4 (1. d4) *";

        assertEquals(List.of(new RecordedVariation(1, List.of(new Move("d4")), Annotations.NONE)), reader.variationsOf(pgn));
    }

    @Test
    void should_read_the_proposed_lines_of_a_game_with_a_very_long_player_name() {
        String pgn = "[White \"" + "a".repeat(100_000) + "\"]\n\n1. e4 (1. d4) *";

        assertEquals(List.of(new RecordedVariation(1, List.of(new Move("d4")), Annotations.NONE)), reader.variationsOf(pgn));
    }

    @Test
    void should_refuse_a_text_that_tells_no_game() {
        assertThrows(UnreadablePgn.class, () -> reader.read("this is not a game"));
    }

    @Test
    void should_refuse_a_text_that_tells_several_games() {
        assertThrows(UnreadablePgn.class, () -> reader.read("1. e4 e5 *\n\n1. d4 d5 *"));
    }

    @Test
    void should_refuse_a_pgn_in_which_chesslib_finds_an_illegal_move_of_a_piece() {
        assertThrows(UnreadablePgn.class, () -> reader.read("1. Nf3 Nf6 2. Ke2 *"));
    }

    @Test
    void should_read_a_game_pasted_without_its_result() {
        RecordedGame game = reader.read("1. Nf3 Nf6");

        assertEquals(List.of(new Move("Nf3"), new Move("Nf6")), game.moves());
    }

    @Test
    void should_read_a_game_with_tags_pasted_without_its_result() {
        RecordedGame game = reader.read("""
                [Event "Casual"]

                1. e4 e5""");

        assertEquals(List.of(new Move("e4"), new Move("e5")), game.moves());
    }

    @Test
    void should_refuse_an_empty_text() {
        assertThrows(UnreadablePgn.class, () -> reader.read(""));
    }

    @Test
    void should_read_the_comments_apart_from_the_moves_of_a_commented_game() {
        String pgn = "1. e4 {Le centre (déjà).} 1... e5 $1 {Réponse.} (1... c5) 2. Nf3 1-0";

        assertEquals(List.of(new Move("e4"), new Move("e5"), new Move("Nf3")), reader.read(pgn).moves());
        assertEquals(Map.of(1, "Le centre (déjà).", 2, "Réponse."), reader.commentsOf(pgn));
        assertEquals(List.of(new RecordedVariation(2, List.of(new Move("c5")), Annotations.NONE)), reader.variationsOf(pgn));
    }
}
