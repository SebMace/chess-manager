package chessmoves.commentmove;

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
import chessmoves.domain.UnwritableComment;
import chessmoves.domain.VariationStep;
import chessmoves.judgemove.JudgeMove;
import chessmoves.keepgame.KeepGame;
import chessmoves.ports.InMemoryKeptGames;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CommentMoveTests {
    private static final OwnerId PLAYER = new OwnerId(new UUID(0, 7));

    private final InMemoryKeptGames keptGames = new InMemoryKeptGames();
    private final CommentMove commentMove = new CommentMove(new ChesslibPgnReader(), new ChesslibRules(), keptGames);

    @Test
    void should_write_the_comment_after_the_move_and_number_the_answer() {
        GameId id = kept("e4", "e5", "Nf3");

        commentMove.comment(PLAYER, id, 1, "Prend le centre.");

        assertEquals("1. e4 {Prend le centre.} 1... e5 2. Nf3 1-0", movetext());
    }

    @Test
    void should_write_the_comment_between_the_judgement_and_the_line_proposed() {
        GameId id = kept("e4", "e5");
        keptGames.rewrite(PLAYER, id, keptGames.keptBy(PLAYER).getFirst().pgn().replace("1. e4 e5", "1. e4 $1 (1. d4) 1... e5"));

        commentMove.comment(PLAYER, id, 1, "Bien.");

        assertEquals("1. e4 $1 {Bien.} (1. d4) 1... e5 1-0", movetext());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Après 2. Cf3 (ou 2. Fc4) : $4 ; 1-0",
            "[White \"Personne\"] { accolade ouverte",
            "Le pion d4 tombe. 1/2-1/2"})
    void should_keep_a_comment_whatever_it_looks_like(String comment) {
        GameId id = kept("e4", "e5", "Nf3");

        commentMove.comment(PLAYER, id, 3, comment);

        assertEquals(Map.of(3, comment), commentMove.commentsOf(PLAYER, id).orElseThrow());
        commentMove.comment(PLAYER, id, 1, "Relu.");
        assertEquals(Map.of(1, "Relu.", 3, comment), commentMove.commentsOf(PLAYER, id).orElseThrow());
    }

    @Test
    void should_write_a_comment_on_one_line() {
        GameId id = kept("e4");

        commentMove.comment(PLAYER, id, 1, "  Prend le centre.\n\nEt ouvre le fou.  ");

        assertEquals("1. e4 {Prend le centre. Et ouvre le fou.} 1-0", movetext());
    }

    @Test
    void should_keep_the_comment_when_the_move_is_judged() {
        GameId id = kept("e4", "e5");
        commentMove.comment(PLAYER, id, 2, "Symétrique.");

        new JudgeMove(new ChesslibPgnReader(), new ChesslibRules(), keptGames).judge(PLAYER, id, 2, MoveJudgement.GOOD);

        assertEquals("1. e4 e5 $1 {Symétrique.} 1-0", movetext());
    }

    @Test
    void should_withdraw_the_comment_of_a_move() {
        GameId id = kept("e4", "e5");
        commentMove.comment(PLAYER, id, 1, "Bien.");

        commentMove.withdraw(PLAYER, id, 1);

        assertEquals("1. e4 e5 1-0", movetext());
    }

    @Test
    void should_withdraw_the_comment_left_blank() {
        GameId id = kept("e4");
        commentMove.comment(PLAYER, id, 1, "Bien.");

        commentMove.comment(PLAYER, id, 1, " \n ");

        assertEquals("1. e4 1-0", movetext());
    }

    @Test
    void should_refuse_a_comment_holding_the_brace_that_closes_it() {
        GameId id = kept("e4");
        String before = keptGames.keptBy(PLAYER).getFirst().pgn();

        assertThrows(UnwritableComment.class, () -> commentMove.comment(PLAYER, id, 1, "Bien } 2. d4"));
        assertEquals(before, keptGames.keptBy(PLAYER).getFirst().pgn());
    }

    @Test
    void should_refuse_to_comment_a_game_still_being_entered() {
        GameId id = keep(GameResult.UNKNOWN, "e4");

        assertThrows(GameStillInProgress.class, () -> commentMove.comment(PLAYER, id, 1, "Bien."));
    }

    @Test
    void should_answer_nothing_when_no_game_has_this_identifier() {
        assertEquals(Optional.empty(), commentMove.comment(PLAYER, GameId.random(), 1, "Bien."));
        assertEquals(List.of(), keptGames.keptBy(PLAYER));
    }

    @Test
    void should_comment_a_move_of_a_variation_and_withdraw_the_comment() {
        GameId id = kept("e4", "e5");
        keptGames.rewrite(PLAYER, id, keptGames.keptBy(PLAYER).getFirst().pgn().replace("1. e4 e5", "1. e4 (1. d4 $1 d5) 1... e5"));

        commentMove.commentInVariation(PLAYER, id, new VariationStep(1, 1), "Autre centre (fermé) : $4.");
        assertEquals("1. e4 (1. d4 $1 {Autre centre (fermé) : $4.} 1... d5) 1... e5 1-0", movetext());
        assertEquals(Map.of(), commentMove.commentsOf(PLAYER, id).orElseThrow());

        commentMove.withdrawInVariation(PLAYER, id, new VariationStep(1, 1));
        assertEquals("1. e4 (1. d4 $1 d5) 1... e5 1-0", movetext());
    }

    @Test
    void should_refuse_a_comment_on_a_variation_holding_the_brace_that_closes_it() {
        GameId id = kept("e4");
        keptGames.rewrite(PLAYER, id, keptGames.keptBy(PLAYER).getFirst().pgn().replace("1. e4", "1. e4 (1. d4)"));
        String before = keptGames.keptBy(PLAYER).getFirst().pgn();

        assertThrows(UnwritableComment.class,
                () -> commentMove.commentInVariation(PLAYER, id, new VariationStep(1, 1), "Bien } 2. d4"));
        assertEquals(before, keptGames.keptBy(PLAYER).getFirst().pgn());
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
