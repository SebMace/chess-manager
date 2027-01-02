package acceptance.steps;

import java.util.UUID;
import chessmoves.domain.OwnerId;
import chessmoves.chesslib.ChesslibPgnReader;
import chessmoves.chesslib.ChesslibRules;
import chessmoves.deletegame.DeleteGame;
import chessmoves.domain.GameResult;
import chessmoves.domain.Move;
import chessmoves.domain.Players;
import chessmoves.keepgame.KeepGame;
import chessmoves.keptgames.ConsultKeptGames;
import chessmoves.keptgames.ListedGame;
import chessmoves.ports.InMemoryKeptGames;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class KeptGamesSteps {
    private static final OwnerId PLAYER = new OwnerId(new UUID(0, 7));

    private final InMemoryKeptGames keptGames = new InMemoryKeptGames();
    private final KeepGame keepGame = new KeepGame(new ChesslibPgnReader(), new ChesslibRules(), keptGames);
    private final ConsultKeptGames consultKeptGames = new ConsultKeptGames(keptGames);
    private final DeleteGame deleteGame = new DeleteGame(keptGames);
    private List<ListedGame> consulted = List.of();

    @Given("a kept game of {string} against {string}, won by white")
    public void keptGame(String white, String black) {
        keepGame.keep(PLAYER, List.of(new Move("e4")), new Players(white, black), GameResult.WHITE_WINS);
    }

    @When("the player consults the kept games")
    public void playerConsults() {
        consulted = consultKeptGames.keptGames(PLAYER);
    }

    @When("the player deletes the game of {string} against {string}")
    public void playerDeletes(String white, String black) {
        consultKeptGames.keptGames(PLAYER).stream()
                .filter(game -> game.players().equals(new Players(white, black)))
                .forEach(game -> deleteGame.delete(PLAYER, game.id()));
    }

    @Then("the kept games are {string}")
    public void keptGamesAre(String expected) {
        assertEquals(expected, consulted.stream()
                .map(game -> "%s - %s %s".formatted(game.players().white(), game.players().black(),
                        game.result() == GameResult.WHITE_WINS ? "1-0" : game.result()))
                .collect(Collectors.joining(", ")));
    }
}
