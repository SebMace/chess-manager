package chessmoves.judgemove;

import java.util.UUID;
import chessmoves.domain.OwnerId;
import chessmoves.chesslib.ChesslibPgnReader;
import chessmoves.chesslib.ChesslibRules;
import chessmoves.domain.GameId;
import chessmoves.domain.GameResult;
import chessmoves.domain.GameStillInProgress;
import chessmoves.domain.Move;
import chessmoves.domain.MoveJudgement;
import chessmoves.domain.Players;
import chessmoves.domain.VariationStep;
import chessmoves.keepgame.KeepGame;
import chessmoves.ports.InMemoryKeptGames;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JudgeMoveTests {
    private static final OwnerId PLAYER = new OwnerId(new UUID(0, 7));

    private final InMemoryKeptGames keptGames = new InMemoryKeptGames();
    private final JudgeMove judgeMove = new JudgeMove(new ChesslibPgnReader(), new ChesslibRules(), keptGames);

    @ParameterizedTest
    @CsvSource({"VERY_GOOD, $3", "GOOD, $1", "INTERESTING, $5", "DUBIOUS, $6", "BAD, $2", "VERY_BAD, $4"})
    void should_write_the_judgement_after_the_move_judged(MoveJudgement judgement, String sign) {
        GameId id = kept("e4", "e5", "Nf3");

        judgeMove.judge(PLAYER, id, 2, judgement);

        assertEquals("1. e4 e5 " + sign + " 2. Nf3 1-0", movetext());
    }

    @Test
    void should_keep_the_judgements_of_other_moves_and_the_lines_proposed() {
        GameId id = kept("e4", "e5", "Nf3");
        keptGames.rewrite(PLAYER, id, keptGames.keptBy(PLAYER).getFirst().pgn().replace("1. e4 e5", "1. e4 (1. d4) 1... e5"));

        judgeMove.judge(PLAYER, id, 1, MoveJudgement.GOOD);
        judgeMove.judge(PLAYER, id, 3, MoveJudgement.BAD);

        assertEquals("1. e4 $1 (1. d4) 1... e5 2. Nf3 $2 1-0", movetext());
        assertEquals(Map.of(1, MoveJudgement.GOOD, 3, MoveJudgement.BAD),
                judgeMove.judgementsOf(PLAYER, id).orElseThrow());
    }

    @Test
    void should_withdraw_the_judgement_of_a_move() {
        GameId id = kept("e4", "e5");
        judgeMove.judge(PLAYER, id, 1, MoveJudgement.GOOD);

        judgeMove.withdraw(PLAYER, id, 1);

        assertEquals("1. e4 e5 1-0", movetext());
    }

    @Test
    void should_refuse_to_judge_a_move_of_a_game_still_being_entered() {
        GameId id = keep(GameResult.UNKNOWN, "e4", "e5");
        String saved = keptGames.keptBy(PLAYER).getFirst().pgn();

        assertThrows(GameStillInProgress.class, () -> judgeMove.judge(PLAYER, id, 1, MoveJudgement.GOOD));
        assertEquals(saved, keptGames.keptBy(PLAYER).getFirst().pgn());
    }

    @Test
    void should_answer_nothing_when_no_game_has_this_identifier() {
        assertEquals(Optional.empty(), judgeMove.judge(PLAYER, GameId.random(), 1, MoveJudgement.GOOD));
        assertEquals(List.of(), keptGames.keptBy(PLAYER));
    }

    @Test
    void should_judge_a_move_of_a_variation_without_touching_what_the_game_already_says() {
        GameId id = kept("e4", "e5");
        keptGames.rewrite(PLAYER, id, keptGames.keptBy(PLAYER).getFirst().pgn()
                .replace("1. e4 e5", "1. e4 $5 (1. d4 d5 {Solide.}) 1... e5"));

        judgeMove.judgeInVariation(PLAYER, id, new VariationStep(1, 2), MoveJudgement.GOOD);
        assertEquals("1. e4 $5 (1. d4 d5 $1 {Solide.}) 1... e5 1-0", movetext());

        judgeMove.judge(PLAYER, id, 2, MoveJudgement.BAD);
        assertEquals("1. e4 $5 (1. d4 d5 $1 {Solide.}) 1... e5 $2 1-0", movetext());

        judgeMove.withdrawInVariation(PLAYER, id, new VariationStep(1, 2));
        assertEquals("1. e4 $5 (1. d4 d5 {Solide.}) 1... e5 $2 1-0", movetext());
    }

    private String movetext() {
        String pgn = keptGames.keptBy(PLAYER).getFirst().pgn();
        return pgn.substring(pgn.indexOf("\n\n")).strip();
    }

    private GameId kept(String... sans) {
        return keep(GameResult.WHITE_WINS, sans);
    }

    private GameId keep(GameResult result, String... sans) {
        KeepGame keepGame = new KeepGame(new ChesslibPgnReader(), new ChesslibRules(), keptGames);
        return keepGame.keep(PLAYER, Stream.of(sans).map(Move::new).toList(),
                new Players("Alice Bernard", "Hugo Dubois"), result).id();
    }
}
