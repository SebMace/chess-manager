package chessmoves.domain;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GameTests {
    private static final Move NF3 = new Move("Nf3");
    private static final Move NF6 = new Move("Nf6");
    private static final Position AFTER_NF3 = new Position("rnbqkbnr/pppppppp/8/8/8/5N2/PPPPPPPP/RNBQKB1R b KQkq - 1 1");
    private static final Position AFTER_NF6 = new Position("rnbqkb1r/pppppppp/5n2/8/8/5N2/PPPPPPPP/RNBQKB1R w KQkq - 2 2");

    @Test
    void should_start_from_its_starting_position_without_any_move() {
        Game game = Game.startingFrom(Position.STANDARD);

        assertEquals(Position.STANDARD, game.startingPosition());
        assertEquals(List.of(), game.playedMoves());
    }

    @Test
    void should_record_a_move_with_the_position_the_rules_give() {
        Game game = Game.startingFrom(Position.STANDARD);

        game.play(NF3, leadingTo((position, move) -> AFTER_NF3));

        assertEquals(List.of(new PlayedMove(NF3, AFTER_NF3)), game.playedMoves());
    }

    @Test
    void should_play_each_move_from_the_position_the_previous_move_led_to() {
        Game game = Game.startingFrom(Position.STANDARD);
        Map<Position, Position> nextPosition = Map.of(Position.STANDARD, AFTER_NF3, AFTER_NF3, AFTER_NF6);
        ChessRules rules = leadingTo((position, move) -> nextPosition.get(position));

        game.play(NF3, rules);
        game.play(NF6, rules);

        assertEquals(List.of(new PlayedMove(NF3, AFTER_NF3), new PlayedMove(NF6, AFTER_NF6)), game.playedMoves());
    }

    @Test
    void should_keep_its_moves_when_the_rules_forbid_one() {
        Game game = Game.startingFrom(Position.STANDARD);
        game.play(NF3, leadingTo((position, move) -> AFTER_NF3));
        ChessRules forbidding = leadingTo((position, move) -> {
            throw new IllegalMove(position, move);
        });

        IllegalMove refusal = assertThrows(IllegalMove.class, () -> game.play(new Move("e4"), forbidding));

        assertEquals("The move 1... e4 is illegal", refusal.getMessage());
        assertEquals(List.of(new PlayedMove(NF3, AFTER_NF3)), game.playedMoves());
    }

    @Test
    void should_record_the_move_made_on_the_board_as_the_rules_write_it() {
        Game game = Game.startingFrom(Position.STANDARD);
        ChessRules rules = new ChessRules() {
            public Position positionAfter(Position position, Move move) {
                return AFTER_NF3;
            }

            public String onlyOriginReaching(Position position, String square) {
                throw new AssertionError("No square is chosen here");
            }

            public Move written(Position position, BoardMove move) {
                return NF3;
            }
        };

        game.playOnBoard(new BoardMove("g1", "f3", BoardMove.Promotion.NONE), rules);

        assertEquals(List.of(new PlayedMove(NF3, AFTER_NF3)), game.playedMoves());
    }

    @Test
    void should_write_the_line_proposed_instead_of_a_move_in_parentheses_after_it() {
        Game game = gameOf("Nf3", "Nf6");

        game.propose(moves("e4"), 1, PASSING_THE_TURN);

        assertEquals("1. Nf3 (1. e4) 1... Nf6 *", movetextOf(game));
    }

    @Test
    void should_number_a_line_proposed_instead_of_a_black_move_as_a_score_sheet_does() {
        Game game = gameOf("Nf3", "Nf6", "c4");

        game.propose(moves("d5", "c4", "e6"), 2, PASSING_THE_TURN);

        assertEquals("1. Nf3 Nf6 (1... d5 2. c4 e6) 2. c4 *", movetextOf(game));
    }

    @Test
    void should_refuse_a_proposal_that_starts_with_the_move_played() {
        Game game = gameOf("Nf3", "Nf6");

        SameAsPlayedMove refusal = assertThrows(SameAsPlayedMove.class,
                () -> game.propose(moves("Nf6", "c4"), 2, PASSING_THE_TURN));

        assertEquals("1... Nf6", refusal.numberedMove());
        assertEquals(List.of(), game.variations());
    }

    @Test
    void should_refuse_a_proposal_instead_of_a_move_that_was_not_played() {
        Game game = gameOf("Nf3");

        assertThrows(IllegalArgumentException.class, () -> game.propose(moves("e4"), 2, PASSING_THE_TURN));
    }

    @Test
    void should_keep_only_the_last_line_proposed_instead_of_a_move() {
        Game game = gameOf("Nf3", "Nf6");

        game.propose(moves("e4"), 1, PASSING_THE_TURN);
        game.propose(moves("d4", "d5"), 1, PASSING_THE_TURN);

        assertEquals("1. Nf3 (1. d4 d5) 1... Nf6 *", movetextOf(game));
    }

    @Test
    void should_withdraw_a_proposal_when_no_move_is_left_in_it() {
        Game game = gameOf("Nf3", "Nf6");
        game.propose(moves("e4"), 1, PASSING_THE_TURN);

        game.propose(List.of(), 1, PASSING_THE_TURN);

        assertEquals("1. Nf3 Nf6 *", movetextOf(game));
    }

    @Test
    void should_write_the_judgement_of_a_move_of_a_variation_inside_its_parentheses() {
        Game game = gameOf("Nf3", "Nf6");
        game.propose(moves("e4", "e5"), 1, PASSING_THE_TURN);

        game.judgeInVariation(new VariationStep(1, 2), MoveJudgement.GOOD);

        assertEquals("1. Nf3 (1. e4 e5 $1) 1... Nf6 *", movetextOf(game));
    }

    @Test
    void should_number_the_answer_to_a_commented_move_of_a_variation() {
        Game game = gameOf("Nf3", "Nf6");
        game.propose(moves("e4", "e5"), 1, PASSING_THE_TURN);

        game.commentInVariation(new VariationStep(1, 1), "Prend le centre.");

        assertEquals("1. Nf3 (1. e4 {Prend le centre.} 1... e5) 1... Nf6 *", movetextOf(game));
    }

    @Test
    void should_withdraw_the_annotations_of_a_move_of_a_variation() {
        Game game = annotatedVariation();

        game.withdrawJudgementInVariation(new VariationStep(1, 1));
        game.commentInVariation(new VariationStep(1, 2), " ");

        assertEquals("1. Nf3 (1. e4 {Centre.} 1... e5 $2) 1... Nf6 *", movetextOf(game));
    }

    @Test
    void should_refuse_to_annotate_a_move_that_no_variation_holds() {
        Game game = gameOf("Nf3", "Nf6");
        game.propose(moves("e4"), 1, PASSING_THE_TURN);

        for (VariationStep absent : List.of(new VariationStep(1, 0), new VariationStep(1, 2), new VariationStep(2, 1))) {
            assertThrows(IllegalArgumentException.class, () -> game.judgeInVariation(absent, MoveJudgement.GOOD));
            assertThrows(IllegalArgumentException.class, () -> game.withdrawJudgementInVariation(absent));
            assertThrows(IllegalArgumentException.class, () -> game.commentInVariation(absent, "Bien."));
        }
    }

    @Test
    void should_keep_the_annotations_of_a_variation_that_goes_on() {
        Game game = annotatedVariation();

        game.propose(moves("e4", "e5", "d4"), 1, PASSING_THE_TURN);

        assertEquals("1. Nf3 (1. e4 $1 {Centre.} 1... e5 $2 {Copie.} 2. d4) 1... Nf6 *", movetextOf(game));
    }

    @Test
    void should_drop_only_the_annotations_of_the_move_taken_back_from_a_variation() {
        Game game = annotatedVariation();

        game.propose(moves("e4"), 1, PASSING_THE_TURN);
        game.propose(moves("e4", "e5"), 1, PASSING_THE_TURN);

        assertEquals("1. Nf3 (1. e4 $1 {Centre.} 1... e5) 1... Nf6 *", movetextOf(game));
    }

    @Test
    void should_drop_the_annotations_of_a_variation_from_the_first_move_that_changes() {
        Game game = annotatedVariation();

        game.propose(moves("d4", "e5"), 1, PASSING_THE_TURN);

        assertEquals("1. Nf3 (1. d4 e5) 1... Nf6 *", movetextOf(game));
    }

    @Test
    void should_write_the_evaluation_of_a_position_between_the_judgement_and_the_comment_of_its_move() {
        Game game = gameOf("Nf3", "Nf6");
        game.comment(1, "Souple.");
        game.judge(1, MoveJudgement.GOOD);

        game.evaluate(1, PositionEvaluation.WHITE_SLIGHTLY_BETTER);

        assertEquals("1. Nf3 $1 $14 {Souple.} 1... Nf6 *", movetextOf(game));
    }

    @Test
    void should_keep_only_the_last_evaluation_of_a_position() {
        Game game = gameOf("Nf3", "Nf6");

        game.evaluate(2, PositionEvaluation.UNCLEAR);
        game.evaluate(2, PositionEvaluation.EQUAL);

        assertEquals("1. Nf3 Nf6 $10 *", movetextOf(game));
    }

    @Test
    void should_withdraw_the_evaluation_of_a_position_and_leave_the_judgement_of_its_move() {
        Game game = gameOf("Nf3", "Nf6");
        game.judge(1, MoveJudgement.GOOD);
        game.evaluate(1, PositionEvaluation.UNCLEAR);

        game.withdrawEvaluation(1);

        assertEquals("1. Nf3 $1 Nf6 *", movetextOf(game));
    }

    @Test
    void should_refuse_to_evaluate_a_position_that_no_move_led_to() {
        Game game = gameOf("Nf3");

        assertThrows(IllegalArgumentException.class, () -> game.evaluate(0, PositionEvaluation.EQUAL));
        assertThrows(IllegalArgumentException.class, () -> game.withdrawEvaluation(2));
    }

    private static Game annotatedVariation() {
        Game game = gameOf("Nf3", "Nf6");
        game.propose(moves("e4", "e5"), 1, PASSING_THE_TURN);
        game.judgeInVariation(new VariationStep(1, 1), MoveJudgement.GOOD);
        game.commentInVariation(new VariationStep(1, 1), "Centre.");
        game.judgeInVariation(new VariationStep(1, 2), MoveJudgement.BAD);
        game.commentInVariation(new VariationStep(1, 2), "Copie.");
        return game;
    }

    /** Rules that only pass the turn: enough to see how a line is numbered. */
    private static final ChessRules PASSING_THE_TURN = leadingTo((position, move) -> {
        String[] fields = position.fen().split(" ");
        boolean white = fields[1].equals("w");
        int number = Integer.parseInt(fields[5]);
        return new Position(move.san() + " " + (white ? "b" : "w") + " - - 0 " + (white ? number : number + 1));
    });

    private static List<Move> moves(String... sans) {
        return Stream.of(sans).map(Move::new).toList();
    }

    private static Game gameOf(String... sans) {
        Game game = Game.startingFrom(Position.STANDARD);
        moves(sans).forEach(move -> game.play(move, PASSING_THE_TURN));
        return game;
    }

    private static String movetextOf(Game game) {
        String pgn = game.pgn(new Players("", ""), GameResult.UNKNOWN);
        return pgn.substring(pgn.indexOf("\n\n")).strip();
    }

    private static ChessRules leadingTo(BiFunction<Position, Move, Position> nextPosition) {
        return new ChessRules() {
            public Position positionAfter(Position position, Move move) {
                return nextPosition.apply(position, move);
            }

            public String onlyOriginReaching(Position position, String square) {
                throw new AssertionError("No square is chosen here");
            }

            public Move written(Position position, BoardMove move) {
                throw new AssertionError("No move is made on the board here");
            }
        };
    }
}
