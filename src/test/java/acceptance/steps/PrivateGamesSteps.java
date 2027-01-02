package acceptance.steps;

import chessmoves.addvariation.AddVariation;
import chessmoves.chesslib.ChesslibPgnReader;
import chessmoves.chesslib.ChesslibRules;
import chessmoves.commentmove.CommentMove;
import chessmoves.deletegame.DeleteGame;
import chessmoves.domain.GameId;
import chessmoves.domain.GameResult;
import chessmoves.domain.Move;
import chessmoves.domain.MoveJudgement;
import chessmoves.domain.OwnerId;
import chessmoves.domain.Players;
import chessmoves.judgemove.JudgeMove;
import chessmoves.keepgame.KeepGame;
import chessmoves.keptgames.ConsultKeptGames;
import chessmoves.keptgames.ListedGame;
import chessmoves.ports.InMemoryKeptGames;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class PrivateGamesSteps {
    private final InMemoryKeptGames keptGames = new InMemoryKeptGames();
    private final KeepGame keepGame = new KeepGame(new ChesslibPgnReader(), new ChesslibRules(), keptGames);
    private final ConsultKeptGames consultKeptGames = new ConsultKeptGames(keptGames);
    private final AddVariation addVariation = new AddVariation(new ChesslibPgnReader(), new ChesslibRules(), keptGames);
    private final JudgeMove judgeMove = new JudgeMove(new ChesslibPgnReader(), new ChesslibRules(), keptGames);
    private final CommentMove commentMove = new CommentMove(new ChesslibPgnReader(), new ChesslibRules(), keptGames);
    private final DeleteGame deleteGame = new DeleteGame(keptGames);

    private GameId game;
    private ListedGame asLeft;
    private List<ListedGame> found;
    private final List<Optional<?>> answers = new ArrayList<>();

    @Given("{string} has kept a game she can still annotate")
    public void hasKeptAGame(String player) {
        game = keepGame.keep(named(player), List.of(new Move("e4")), new Players(player, "Hugo"),
                GameResult.WHITE_WINS).id();
        asLeft = consultKeptGames.keptGames(named(player)).getFirst();
    }

    @When("{string} looks for their games")
    public void looksForTheirGames(String player) {
        found = consultKeptGames.keptGames(named(player));
    }

    @Then("{string} finds no game")
    public void findsNoGame(String player) {
        assertEquals(List.of(), found);
    }

    @When("{string} tries to read and annotate the game of {string}")
    public void triesToReadAndAnnotate(String player, String owner) {
        OwnerId other = named(player);
        answers.add(addVariation.variationsOf(other, game));
        answers.add(addVariation.propose(other, game, 1, List.of(new Move("d4"))));
        answers.add(judgeMove.judgementsOf(other, game));
        answers.add(judgeMove.judge(other, game, 1, MoveJudgement.BAD));
        answers.add(judgeMove.withdraw(other, game, 1));
        answers.add(commentMove.commentsOf(other, game));
        answers.add(commentMove.comment(other, game, 1, "Pas le mien."));
        answers.add(commentMove.withdraw(other, game, 1));
    }

    @Then("{string} does not find the game")
    public void doesNotFindTheGame(String player) {
        assertTrue(answers.stream().allMatch(Optional::isEmpty), answers.toString());
    }

    @When("{string} tries to delete and to finish the game of {string}")
    public void triesToDeleteAndToFinish(String player, String owner) {
        answers.add(keepGame.keepAgain(named(player), game, List.of(new Move("d4")), new Players(player, player),
                GameResult.DRAW));
        deleteGame.delete(named(player), game);
    }

    @Then("{string} finds her game as she left it")
    public void findsHerGameAsSheLeftIt(String player) {
        assertEquals(List.of(asLeft), consultKeptGames.keptGames(named(player)));
    }

    private static OwnerId named(String player) {
        return new OwnerId(UUID.nameUUIDFromBytes(player.getBytes(StandardCharsets.UTF_8)));
    }
}
