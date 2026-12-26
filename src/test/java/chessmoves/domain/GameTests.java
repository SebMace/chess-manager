package chessmoves.domain;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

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
