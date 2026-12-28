package acceptance.steps;

import chessmoves.chesslib.ChesslibPgnReader;
import chessmoves.chesslib.ChesslibRules;
import chessmoves.domain.Game;
import chessmoves.domain.GameResult;
import chessmoves.domain.PlayedMove;
import chessmoves.domain.Position;
import chessmoves.replaygame.ReplayGame;
import chessmoves.replaygame.ReplayedGame;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ReplayGameSteps {
    private final ReplayGame replayGame = new ReplayGame(new ChesslibPgnReader(), new ChesslibRules());
    private Game game;
    private GameResult result;
    private RuntimeException refusal;

    @When("the player replays the PGN {string}")
    public void replayPgn(String pgn) {
        replay(pgn);
    }

    @When("the player replays this PGN:")
    public void replayThisPgn(String pgn) {
        replay(pgn);
    }

    @Then("the game starts from the standard position")
    public void gameStartsFromStandardPosition() {
        assertEquals(Position.STANDARD, game.startingPosition());
    }

    @Then("the game starts from the position {string}")
    public void gameStartsFromPosition(String fen) {
        assertEquals(new Position(fen), game.startingPosition());
    }

    @Then("the game has no move")
    public void gameHasNoMove() {
        assertTrue(game.playedMoves().isEmpty());
    }

    @Then("the player sees these moves, each with the position it leads to:")
    public void playerSeesMoves(DataTable moves) {
        List<Map<String, String>> expected = moves.asMaps();
        List<PlayedMove> played = game.playedMoves();
        assertEquals(expected.size(), played.size());
        for (int index = 0; index < expected.size(); index++) {
            assertEquals(expected.get(index).get("move"), played.get(index).move().san());
            assertEquals(expected.get(index).get("position"), played.get(index).position().fen());
        }
    }

    @Then("the player sees that White won")
    public void playerSeesThatWhiteWon() {
        assertEquals(GameResult.WHITE_WINS, result);
    }

    @Then("the player sees that Black won")
    public void playerSeesThatBlackWon() {
        assertEquals(GameResult.BLACK_WINS, result);
    }

    @Then("the player sees that the game was drawn")
    public void playerSeesThatTheGameWasDrawn() {
        assertEquals(GameResult.DRAW, result);
    }

    @Then("the player sees that no result is written")
    public void playerSeesThatNoResultIsWritten() {
        assertEquals(GameResult.UNKNOWN, result);
    }

    @Then("the player is told that the move {} is illegal")
    public void playerIsToldMoveIsIllegal(String numberedMove) {
        assertEquals("The move " + numberedMove + " is illegal", refusal.getMessage());
    }

    @Then("the player is told that the PGN must tell exactly one game")
    public void playerIsToldPgnMustTellOneGame() {
        assertEquals("The PGN must tell exactly one game", refusal.getMessage());
    }

    private void replay(String pgn) {
        try {
            ReplayedGame replayed = replayGame.replay(pgn);
            game = replayed.game();
            result = replayed.result();
        } catch (RuntimeException refused) {
            refusal = refused;
        }
    }
}
