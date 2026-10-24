package acceptance.steps;

import acceptance.support.ClubsByName;
import acceptance.support.CreatedCompetitions;
import acceptance.support.PlayersOfClubs;
import acceptance.support.ScheduledMatches;
import competition.domain.BoardResult;
import competition.domain.GameResult;
import competition.domain.Match;
import competition.recordmatchresults.PlayedBoard;
import competition.recordmatchresults.RecordMatchResults;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class RecordMatchResultsSteps {
    private final CreatedCompetitions created;
    private final ClubsByName clubs;
    private final ScheduledMatches matches;
    private final PlayersOfClubs players = new PlayersOfClubs();

    public RecordMatchResultsSteps(CreatedCompetitions created, ClubsByName clubs, ScheduledMatches matches) {
        this.created = created;
        this.clubs = clubs;
        this.matches = matches;
    }

    @Given("the club {string} has the players:")
    public void theClubHasThePlayers(String club, DataTable table) {
        for (Map<String, String> row : table.asMaps()) {
            players.add(clubs.idOf(club), row.get("player"), Integer.parseInt(row.get("rating")));
        }
    }

    @When("the administrator records the results of the match of the round {int} of the competition {string}, board by board:")
    public void theAdministratorRecordsTheResults(int round, String competition, DataTable table) {
        Match match = matchOf(round, competition);
        String homeClub = clubs.nameOf(match.home().club());
        String awayClub = clubs.nameOf(match.away().club());
        List<PlayedBoard> boards = table.asMaps().stream()
                .map(row -> new PlayedBoard(Integer.parseInt(row.get("board")),
                        players.ffeIdOf(match.home().club(), row.get(homeClub)),
                        players.ffeIdOf(match.away().club(), row.get(awayClub)),
                        gameResult(row.get("result"))))
                .toList();

        new RecordMatchResults(matches.repository(), players).recordMatchResults(match.id(), boards);
    }

    @Then("the match of the round {int} of the competition {string} has these results, board by board:")
    public void theMatchHasTheseResults(int round, String competition, DataTable table) {
        List<List<String>> expected = table.asMaps().stream()
                .map(row -> List.of(row.get("board"), row.get("white"), row.get("black"), row.get("result")))
                .toList();

        List<List<String>> recorded = matchOf(round, competition).results().stream()
                .map(RecordMatchResultsSteps::line)
                .toList();

        assertEquals(expected, recorded);
    }

    private Match matchOf(int roundNumber, String competition) {
        return matches.repository().inCompetition(created.idOf(competition)).stream()
                .filter(match -> match.round() == roundNumber)
                .findFirst().orElseThrow();
    }

    private static List<String> line(BoardResult board) {
        return List.of(String.valueOf(board.board()), board.white().name(), board.black().name(),
                notation(board.result()));
    }

    /** The results are written as on the sheet of a match, from the point of view of White. */
    private static GameResult gameResult(String notation) {
        return switch (notation) {
            case "1-0" -> GameResult.WHITE_WINS;
            case "½-½" -> GameResult.DRAW;
            case "0-1" -> GameResult.BLACK_WINS;
            default -> throw new IllegalArgumentException("Not a result: " + notation);
        };
    }

    private static String notation(GameResult result) {
        return switch (result) {
            case WHITE_WINS -> "1-0";
            case DRAW -> "½-½";
            case BLACK_WINS -> "0-1";
        };
    }
}
