package acceptance.steps;

import chessmoves.chesslib.ChesslibPgnReader;
import chessmoves.chesslib.ChesslibRules;
import chessmoves.domain.GameResult;
import chessmoves.domain.Move;
import chessmoves.domain.Players;
import chessmoves.keepgame.KeepGame;
import chessmoves.ports.InMemoryKeptGames;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class KeepGameSteps {
    private final InMemoryKeptGames keptGames = new InMemoryKeptGames();
    private final KeepGame keepGame = new KeepGame(new ChesslibPgnReader(), new ChesslibRules(), keptGames);
    private List<Move> entered = List.of();

    @Given("the player has entered the moves {string}")
    public void playerHasEntered(String moves) {
        entered = Arrays.stream(moves.split(" ")).map(Move::new).toList();
    }

    @When("the player keeps the game of {string} against {string}, won by white")
    public void playerKeepsGameWonByWhite(String white, String black) {
        keepGame.keep(entered, new Players(white, black), GameResult.WHITE_WINS);
    }

    @When("the player keeps the game without naming the players, its result unknown")
    public void playerKeepsAnonymousGame() {
        keepGame.keep(entered, new Players("", ""), GameResult.UNKNOWN);
    }

    @Then("the kept game of {string} against {string} reads {string}")
    public void keptGameReads(String white, String black, String movetext) {
        assertKept(white, black, movetext);
    }

    @Then("the kept game of unknown players reads {string}")
    public void keptGameOfUnknownPlayersReads(String movetext) {
        assertKept("?", "?", movetext);
    }

    private void assertKept(String white, String black, String movetext) {
        String pgn = keptGames.all().getFirst().pgn();
        assertTrue(pgn.contains("[White \"" + white + "\"]"), pgn);
        assertTrue(pgn.contains("[Black \"" + black + "\"]"), pgn);
        assertTrue(pgn.endsWith("\n\n" + movetext + "\n"), pgn);
    }
}
