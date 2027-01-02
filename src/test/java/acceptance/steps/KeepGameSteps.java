package acceptance.steps;

import java.util.UUID;
import chessmoves.domain.OwnerId;
import chessmoves.chesslib.ChesslibPgnReader;
import chessmoves.chesslib.ChesslibRules;
import chessmoves.domain.GameResult;
import chessmoves.domain.Move;
import chessmoves.domain.GameId;
import chessmoves.domain.Players;
import chessmoves.keepgame.GameAlreadyOver;
import chessmoves.keepgame.KeepGame;
import chessmoves.keepgame.PlayersAlreadySet;
import chessmoves.ports.InMemoryKeptGames;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.Arrays;
import java.util.List;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class KeepGameSteps {
    private static final OwnerId PLAYER = new OwnerId(new UUID(0, 7));

    private final InMemoryKeptGames keptGames = new InMemoryKeptGames();
    private final KeepGame keepGame = new KeepGame(new ChesslibPgnReader(), new ChesslibRules(), keptGames);
    private List<Move> entered = List.of();
    private GameId kept;
    private GameAlreadyOver refusal;
    private PlayersAlreadySet playersRefusal;
    private final Players players = new Players("Alice Bernard", "Hugo Dubois");

    @Given("the player has entered the moves {string}")
    public void playerHasEntered(String moves) {
        entered = movesOf(moves);
    }

    @Given("a game still going on is saved with the moves {string}")
    public void playerHasSavedForLater(String moves) {
        kept = keepGame.keep(PLAYER, movesOf(moves), players, GameResult.UNKNOWN).id();
    }

    @Given("the player has kept a game won by white with the moves {string}")
    public void playerHasKeptAWonGame(String moves) {
        kept = keepGame.keep(PLAYER, movesOf(moves), players, GameResult.WHITE_WINS).id();
    }

    @When("the player finishes it with the moves {string}, won by white")
    public void playerFinishesIt(String moves) {
        keepGame.keepAgain(PLAYER, kept, movesOf(moves), players, GameResult.WHITE_WINS);
    }

    @When("the player saves {string} for later over it")
    public void playerSavesOverIt(String moves) {
        try {
            keepGame.keepAgain(PLAYER, kept, movesOf(moves), players, GameResult.UNKNOWN);
        } catch (GameAlreadyOver refusal) {
            this.refusal = refusal;
        }
    }

    @Given("a game still going on is saved with the players {string} and {string}")
    public void gameSavedWithPlayers(String white, String black) {
        kept = keepGame.keep(PLAYER, movesOf("e4"), new Players(white, black), GameResult.UNKNOWN).id();
    }

    @When("the player finishes it naming {string} instead of {string}")
    public void playerFinishesItWithOtherPlayers(String instead, String saved) {
        try {
            keepGame.keepAgain(PLAYER, kept, movesOf("e4"), new Players(instead, "NN"), GameResult.DRAW);
        } catch (PlayersAlreadySet refusal) {
            this.playersRefusal = refusal;
        }
    }

    @Then("the player is told that the players of the game are already set")
    public void playerIsToldThePlayersAreSet() {
        assertNotNull(playersRefusal);
    }

    @Then("the player is told that the game is already over")
    public void playerIsToldTheGameIsOver() {
        assertNotNull(refusal);
    }

    @Then("the only kept game reads {string}")
    public void onlyKeptGameReads(String movetext) {
        assertEquals(1, keptGames.keptBy(PLAYER).size());
        String pgn = keptGames.keptBy(PLAYER).getFirst().pgn();
        assertTrue(pgn.endsWith("\n\n" + movetext + "\n"), pgn);
    }

    private static List<Move> movesOf(String moves) {
        return Arrays.stream(moves.split(" ")).map(Move::new).toList();
    }

    @When("the player keeps the game of {string} against {string}, won by white")
    public void playerKeepsGameWonByWhite(String white, String black) {
        keepGame.keep(PLAYER, entered, new Players(white, black), GameResult.WHITE_WINS);
    }

    @When("the player keeps the game without naming the players, its result unknown")
    public void playerKeepsAnonymousGame() {
        keepGame.keep(PLAYER, entered, new Players("", ""), GameResult.UNKNOWN);
    }

    @When("the player keeps the game of {string} rated {int} against a player left unnamed, won by white")
    public void playerKeepsRatedGame(String white, int rating) {
        Players players = new Players(white, "NN", OptionalInt.of(rating), OptionalInt.empty());
        keepGame.keep(PLAYER, entered, players, GameResult.WHITE_WINS);
    }

    @Then("the kept game tells that white is rated {int} and tells no rating for black")
    public void keptGameTellsTheRatingOfWhite(int rating) {
        String pgn = keptGames.keptBy(PLAYER).getFirst().pgn();
        assertTrue(pgn.contains("[WhiteElo \"" + rating + "\"]"), pgn);
        assertTrue(!pgn.contains("BlackElo"), pgn);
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
        String pgn = keptGames.keptBy(PLAYER).getFirst().pgn();
        assertTrue(pgn.contains("[White \"" + white + "\"]"), pgn);
        assertTrue(pgn.contains("[Black \"" + black + "\"]"), pgn);
        assertTrue(pgn.endsWith("\n\n" + movetext + "\n"), pgn);
    }
}
