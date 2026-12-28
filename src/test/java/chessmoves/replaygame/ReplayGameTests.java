package chessmoves.replaygame;

import chessmoves.chesslib.ChesslibPgnReader;
import chessmoves.chesslib.ChesslibRules;
import chessmoves.domain.Game;
import chessmoves.domain.GameResult;
import chessmoves.domain.IllegalMove;
import chessmoves.domain.Move;
import chessmoves.domain.PlayedMove;
import chessmoves.domain.Position;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** chesslib is in memory and deterministic: a fake of the rules would only be a second chess engine. */
class ReplayGameTests {
    private final ReplayGame replayGame = new ReplayGame(new ChesslibPgnReader(), new ChesslibRules());

    @Test
    void should_stay_at_the_standard_position_when_the_game_has_no_move() {
        Game game = replayGame.replay("*").game();

        assertEquals(Position.STANDARD, game.startingPosition());
        assertEquals(List.of(), game.playedMoves());
    }

    @Test
    void should_give_each_move_with_the_position_it_leads_to() {
        Game game = replayGame.replay("1. Nf3 Nf6 *").game();

        assertEquals(List.of(
                new PlayedMove(new Move("Nf3"), new Position("rnbqkbnr/pppppppp/8/8/8/5N2/PPPPPPPP/RNBQKB1R b KQkq - 1 1")),
                new PlayedMove(new Move("Nf6"), new Position("rnbqkb1r/pppppppp/5n2/8/8/5N2/PPPPPPPP/RNBQKB1R w KQkq - 2 2"))),
                game.playedMoves());
    }

    @Test
    void should_start_from_the_position_that_the_pgn_gives() {
        Game game = replayGame.replay("""
                [SetUp "1"]
                [FEN "8/P6k/8/8/8/8/8/K7 w - - 0 1"]

                1. a8=Q *""").game();

        assertEquals(new Position("8/P6k/8/8/8/8/8/K7 w - - 0 1"), game.startingPosition());
        assertEquals(List.of(new PlayedMove(new Move("a8=Q"), new Position("Q7/7k/8/8/8/8/8/K7 b - - 0 1"))),
                game.playedMoves());
    }

    @Test
    void should_give_the_result_that_closes_the_game() {
        assertEquals(GameResult.WHITE_WINS, replayGame.replay("1. e4 e5 1-0").result());
        assertEquals(GameResult.BLACK_WINS, replayGame.replay("1. e4 e5 0-1").result());
        assertEquals(GameResult.DRAW, replayGame.replay("1. e4 e5 1/2-1/2").result());
    }

    @Test
    void should_give_the_result_told_by_the_tag_alone() {
        assertEquals(GameResult.BLACK_WINS, replayGame.replay("[Result \"0-1\"]\n\n1. e4 e5").result());
    }

    @Test
    void should_leave_the_result_unknown_when_the_pgn_tells_none() {
        assertEquals(GameResult.UNKNOWN, replayGame.replay("1. e4 e5").result());
    }

    @Test
    void should_refuse_the_first_move_that_the_rules_forbid() {
        IllegalMove refusal = assertThrows(IllegalMove.class, () -> replayGame.replay("1. Nf3 Nf6 2. e5 *"));

        assertEquals("The move 2. e5 is illegal", refusal.getMessage());
    }
}
