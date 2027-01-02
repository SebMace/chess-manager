package chessmoves.evaluateposition;

import chessmoves.addvariation.AddVariation;
import chessmoves.chesslib.ChesslibPgnReader;
import chessmoves.chesslib.ChesslibRules;
import chessmoves.commentmove.CommentMove;
import chessmoves.domain.GameId;
import chessmoves.domain.GameResult;
import chessmoves.domain.GameStillInProgress;
import chessmoves.domain.Move;
import chessmoves.domain.MoveJudgement;
import chessmoves.domain.OwnerId;
import chessmoves.domain.Players;
import chessmoves.domain.PositionEvaluation;
import chessmoves.judgemove.JudgeMove;
import chessmoves.keepgame.KeepGame;
import chessmoves.ports.InMemoryKeptGames;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EvaluatePositionTests {
    private static final OwnerId PLAYER = new OwnerId(new UUID(0, 7));

    private final InMemoryKeptGames keptGames = new InMemoryKeptGames();
    private final EvaluatePosition evaluatePosition =
            new EvaluatePosition(new ChesslibPgnReader(), new ChesslibRules(), keptGames);

    @ParameterizedTest
    @CsvSource({"EQUAL, $10", "UNCLEAR, $13",
            "WHITE_SLIGHTLY_BETTER, $14", "WHITE_CLEARLY_BETTER, $16", "WHITE_WINNING, $18",
            "BLACK_SLIGHTLY_BETTER, $15", "BLACK_CLEARLY_BETTER, $17", "BLACK_WINNING, $19"})
    void should_write_the_evaluation_after_the_move_that_led_to_the_position(PositionEvaluation evaluation, String sign) {
        GameId id = keep(GameResult.WHITE_WINS, "e4", "e5", "Nf3");

        evaluatePosition.evaluate(PLAYER, id, 2, evaluation);

        assertEquals("1. e4 e5 " + sign + " 2. Nf3 1-0", movetext());
        assertEquals(Map.of(2, evaluation), evaluatePosition.evaluationsOf(PLAYER, id).orElseThrow());
    }

    @Test
    void should_keep_the_evaluation_when_the_game_is_annotated_further() {
        GameId id = keep(GameResult.WHITE_WINS, "e4", "e5");
        evaluatePosition.evaluate(PLAYER, id, 1, PositionEvaluation.UNCLEAR);

        new JudgeMove(new ChesslibPgnReader(), new ChesslibRules(), keptGames).judge(PLAYER, id, 1, MoveJudgement.GOOD);
        new CommentMove(new ChesslibPgnReader(), new ChesslibRules(), keptGames).comment(PLAYER, id, 1, "Centre.");
        new AddVariation(new ChesslibPgnReader(), new ChesslibRules(), keptGames).propose(PLAYER, id, 1, List.of(new Move("d4")));

        assertEquals("1. e4 $1 $13 {Centre.} (1. d4) 1... e5 1-0", movetext());
    }

    @Test
    void should_withdraw_the_evaluation_of_a_position() {
        GameId id = keep(GameResult.WHITE_WINS, "e4", "e5");
        evaluatePosition.evaluate(PLAYER, id, 1, PositionEvaluation.EQUAL);

        evaluatePosition.withdraw(PLAYER, id, 1);

        assertEquals("1. e4 e5 1-0", movetext());
    }

    @Test
    void should_refuse_to_evaluate_a_position_of_a_game_still_being_entered() {
        GameId id = keep(GameResult.UNKNOWN, "e4", "e5");

        assertThrows(GameStillInProgress.class,
                () -> evaluatePosition.evaluate(PLAYER, id, 1, PositionEvaluation.EQUAL));
        assertEquals("1. e4 e5 *", movetext());
    }

    @Test
    void should_answer_nothing_when_no_game_has_this_identifier() {
        assertEquals(Optional.empty(), evaluatePosition.evaluate(PLAYER, GameId.random(), 1, PositionEvaluation.EQUAL));
        assertEquals(List.of(), keptGames.keptBy(PLAYER));
    }

    private String movetext() {
        String pgn = keptGames.keptBy(PLAYER).getFirst().pgn();
        return pgn.substring(pgn.indexOf("\n\n")).strip();
    }

    private GameId keep(GameResult result, String... sans) {
        KeepGame keepGame = new KeepGame(new ChesslibPgnReader(), new ChesslibRules(), keptGames);
        return keepGame.keep(PLAYER, Stream.of(sans).map(Move::new).toList(),
                new Players("Alice Bernard", "Hugo Dubois"), result).id();
    }
}
