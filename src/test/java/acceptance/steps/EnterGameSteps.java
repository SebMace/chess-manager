package acceptance.steps;

import chessmoves.chesslib.ChesslibRules;
import chessmoves.domain.BoardMove;
import chessmoves.domain.BoardMove.Promotion;
import chessmoves.domain.Game;
import chessmoves.domain.Move;
import chessmoves.domain.PlayedMove;
import chessmoves.entergame.EnterGame;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class EnterGameSteps {
    private final EnterGame enterGame = new EnterGame(new ChesslibRules());
    private List<Move> written = new ArrayList<>();
    private RuntimeException refusal;

    @Given("a game where no move has been played")
    public void gameWithoutMove() {
        written = new ArrayList<>();
    }

    @Given("a game that reads {string}")
    public void gameThatReads(String moves) {
        written = Arrays.stream(moves.split(" ")).map(Move::new).toList();
    }

    @When("the player moves from {string} to {string}")
    public void playerMoves(String from, String to) {
        play(new BoardMove(from, to, Promotion.NONE));
    }

    @When("the player moves from {string} to {string} and chooses a knight")
    public void playerMovesAndChoosesKnight(String from, String to) {
        play(new BoardMove(from, to, Promotion.KNIGHT));
    }

    @When("the player chooses the square {string}")
    public void playerChoosesSquare(String square) {
        attempt(() -> enterGame.playOnlyMoveTo(written, square, Promotion.NONE));
    }

    @Then("the player is told that several pieces can move to {string}")
    public void playerIsToldSeveralPiecesReach(String square) {
        assertEquals("Several pieces can move to " + square, refusal.getMessage());
    }

    @Then("the game reads {string}")
    public void gameReads(String moves) {
        assertEquals(moves, written.stream().map(Move::san).collect(Collectors.joining(" ")));
    }

    @Then("the player is told that moving from {string} to {string} is illegal")
    public void playerIsToldMoveIsIllegal(String from, String to) {
        assertEquals("The move from " + from + " to " + to + " is illegal", refusal.getMessage());
    }

    @Then("the player is asked which piece the pawn becomes on {string}")
    public void playerIsAskedForPromotion(String square) {
        assertEquals("The piece the pawn becomes on " + square + " must be chosen", refusal.getMessage());
    }

    private void play(BoardMove move) {
        attempt(() -> enterGame.playOnBoard(written, move));
    }

    private void attempt(Supplier<Game> entry) {
        try {
            written = entry.get().playedMoves().stream().map(PlayedMove::move).toList();
        } catch (RuntimeException refused) {
            refusal = refused;
        }
    }
}
