package acceptance.steps;

import java.util.UUID;
import chessmoves.domain.OwnerId;
import chessmoves.addvariation.AddVariation;
import chessmoves.chesslib.ChesslibPgnReader;
import chessmoves.chesslib.ChesslibRules;
import chessmoves.commentmove.CommentMove;
import chessmoves.domain.Annotations;
import chessmoves.domain.GameId;
import chessmoves.domain.GameResult;
import chessmoves.domain.GameStillInProgress;
import chessmoves.domain.Move;
import chessmoves.domain.MoveJudgement;
import chessmoves.domain.Players;
import chessmoves.domain.VariationStep;
import chessmoves.domain.PositionEvaluation;
import chessmoves.evaluateposition.EvaluatePosition;
import chessmoves.judgemove.JudgeMove;
import chessmoves.keepgame.KeepGame;
import chessmoves.ports.InMemoryKeptGames;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class AnnotationSteps {
    private static final OwnerId PLAYER = new OwnerId(new UUID(0, 7));

    private final InMemoryKeptGames keptGames = new InMemoryKeptGames();
    private final KeepGame keepGame = new KeepGame(new ChesslibPgnReader(), new ChesslibRules(), keptGames);
    private final AddVariation addVariation = new AddVariation(new ChesslibPgnReader(), new ChesslibRules(), keptGames);
    private final JudgeMove judgeMove = new JudgeMove(new ChesslibPgnReader(), new ChesslibRules(), keptGames);
    private final CommentMove commentMove = new CommentMove(new ChesslibPgnReader(), new ChesslibRules(), keptGames);
    private final EvaluatePosition evaluatePosition = new EvaluatePosition(new ChesslibPgnReader(), new ChesslibRules(), keptGames);
    private GameId kept;
    private int replacedMove;
    private GameStillInProgress refusal;

    @Given("the player has kept the game {string}")
    public void playerHasKept(String moves) {
        kept = keepGame.keep(PLAYER, movesOf(moves), new Players("Alice Bernard", "Hugo Dubois"), GameResult.WHITE_WINS).id();
    }

    @Given("the player has saved for later the game {string}")
    public void playerHasSavedForLater(String moves) {
        kept = keepGame.keep(PLAYER, movesOf(moves), new Players("Alice Bernard", "Hugo Dubois"), GameResult.UNKNOWN).id();
    }

    @When("the player proposes {string} instead of {string}")
    public void playerProposes(String line, String playedMove) {
        try {
            replacedMove = halfMoveOf(playedMove);
            addVariation.propose(PLAYER, kept, halfMoveOf(playedMove), movesOf(line));
        } catch (GameStillInProgress refusal) {
            this.refusal = refusal;
        }
    }

    @When("the player judges {string} as {string}")
    public void playerJudges(String playedMove, String judgement) {
        judgeMove.judge(PLAYER, kept, halfMoveOf(playedMove), judgementNamed(judgement));
    }

    @Then("{string} is judged {string}")
    public void moveIsJudged(String playedMove, String judgement) {
        assertEquals(judgementNamed(judgement),
                judgeMove.judgementsOf(PLAYER, kept).orElseThrow().get(halfMoveOf(playedMove)));
    }

    @When("the player comments {string} with {string}")
    public void playerComments(String playedMove, String comment) {
        commentMove.comment(PLAYER, kept, halfMoveOf(playedMove), comment);
    }

    @Then("the comment on {string} is {string}")
    public void commentOnMoveIs(String playedMove, String comment) {
        assertEquals(comment, commentMove.commentsOf(PLAYER, kept).orElseThrow().get(halfMoveOf(playedMove)));
    }

    @When("the player judges {string} of the variation as {string}")
    public void playerJudgesInVariation(String proposedMove, String judgement) {
        judgeMove.judgeInVariation(PLAYER, kept, stepOf(proposedMove), judgementNamed(judgement));
    }

    @Then("{string} of the variation is judged {string}")
    public void moveOfTheVariationIsJudged(String proposedMove, String judgement) {
        assertEquals(judgementNamed(judgement), annotations().judgements().get(stepOf(proposedMove).step()));
    }

    @When("the player comments {string} of the variation with {string}")
    public void playerCommentsInVariation(String proposedMove, String comment) {
        commentMove.commentInVariation(PLAYER, kept, stepOf(proposedMove), comment);
    }

    @Then("the comment on {string} of the variation is {string}")
    public void commentOnMoveOfTheVariationIs(String proposedMove, String comment) {
        assertEquals(comment, annotations().comments().get(stepOf(proposedMove).step()));
    }

    @When("the player evaluates the position after {string} as {string}")
    public void playerEvaluates(String playedMove, String evaluation) {
        try {
            evaluatePosition.evaluate(PLAYER, kept, halfMoveOf(playedMove), evaluationNamed(evaluation));
        } catch (GameStillInProgress refusal) {
            this.refusal = refusal;
        }
    }

    @Then("the position after {string} is evaluated {string}")
    public void positionIsEvaluated(String playedMove, String evaluation) {
        assertEquals(evaluationNamed(evaluation),
                evaluatePosition.evaluationsOf(PLAYER, kept).orElseThrow().get(halfMoveOf(playedMove)));
    }

    @Then("the player is told to finish entering the game first")
    public void playerIsToldToFinishFirst() {
        assertNotNull(refusal);
    }

    @Then("the kept game reads {string}")
    public void keptGameReads(String movetext) {
        String pgn = keptGames.keptBy(PLAYER).getFirst().pgn();
        assertTrue(pgn.endsWith("\n\n" + movetext + "\n"), pgn);
    }

    private Annotations annotations() {
        return addVariation.variationsOf(PLAYER, kept).orElseThrow().variations().getFirst().annotations();
    }

    /** A variation goes on from the move it replaces: its moves have the same numbers as those of the game. */
    private VariationStep stepOf(String proposedMove) {
        return new VariationStep(replacedMove, halfMoveOf(proposedMove) - replacedMove + 1);
    }

    private static MoveJudgement judgementNamed(String judgement) {
        return MoveJudgement.valueOf(judgement.toUpperCase().replace(' ', '_'));
    }

    private static PositionEvaluation evaluationNamed(String evaluation) {
        return PositionEvaluation.valueOf(evaluation.toUpperCase().replace(' ', '_'));
    }

    private static List<Move> movesOf(String moves) {
        return Arrays.stream(moves.split(" ")).map(Move::new).toList();
    }

    /** "2. Nf3" is the third half-move of the game, "2... Nc6" the fourth. */
    private static int halfMoveOf(String numberedMove) {
        int moveNumber = Integer.parseInt(numberedMove.substring(0, numberedMove.indexOf('.')));
        return 2 * moveNumber - (numberedMove.contains("...") ? 0 : 1);
    }
}
