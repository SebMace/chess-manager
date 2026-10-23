package acceptance.steps;

import acceptance.support.ClubsByName;
import acceptance.support.CreatedCompetitions;
import competition.domain.Competition;
import competition.domain.Team;
import competition.engageteam.EngageTeam;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class EngageTeamSteps {
    private final CreatedCompetitions created;
    private final ClubsByName clubs;

    public EngageTeamSteps(CreatedCompetitions created, ClubsByName clubs) {
        this.created = created;
        this.clubs = clubs;
    }

    @Given("the club {string} has engaged a team in the competition {string}")
    @When("the administrator engages a team of the club {string} in the competition {string}")
    public void theAdministratorEngagesATeam(String club, String competition) {
        new EngageTeam(created.repository()).engageTeam(created.idOf(competition), clubs.idOf(club));
    }

    @Then("the club {string} has the team {int} engaged in the competition {string}")
    public void theClubHasTheTeamEngaged(String club, int number, String competition) {
        Competition engaged = created.repository().find(created.idOf(competition)).orElseThrow();
        assertTrue(engaged.teams().contains(new Team(clubs.idOf(club), number)));
    }
}
