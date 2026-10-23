package acceptance.steps;

import acceptance.support.ClubsByName;
import acceptance.support.CreatedCompetitions;
import competition.domain.Match;
import competition.domain.MatchId;
import competition.domain.Team;
import competition.ports.InMemoryMatchRepository;
import competition.schedulematch.ScheduleMatch;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.time.LocalDate;
import java.time.Month;
import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class ScheduleMatchSteps {
    private final CreatedCompetitions created;
    private final ClubsByName clubs;
    private final InMemoryMatchRepository matches = new InMemoryMatchRepository();
    private MatchId scheduled;

    public ScheduleMatchSteps(CreatedCompetitions created, ClubsByName clubs) {
        this.created = created;
        this.clubs = clubs;
    }

    @When("the administrator schedules, for the round {int} of the competition {string} on {int} {word} {int}, the team {int} of the club {string} to receive the team {int} of the club {string}")
    public void theAdministratorSchedulesAMatch(int round, String competition, int day, String month, int year,
                                                int homeNumber, String homeClub, int awayNumber, String awayClub) {
        scheduled = new ScheduleMatch(matches, () -> new MatchId(UUID.randomUUID())).scheduleMatch(
                created.idOf(competition), round, date(day, month, year),
                new Team(clubs.idOf(homeClub), homeNumber), new Team(clubs.idOf(awayClub), awayNumber));
    }

    @Then("the round {int} of the competition {string} has a match on {int} {word} {int} in which the team {int} of the club {string} receives the team {int} of the club {string}")
    public void theRoundHasTheMatch(int round, String competition, int day, String month, int year,
                                    int homeNumber, String homeClub, int awayNumber, String awayClub) {
        Match match = matches.find(scheduled).orElseThrow();

        assertEquals(created.idOf(competition), match.competition());
        assertEquals(round, match.round());
        assertEquals(date(day, month, year), match.date());
        assertEquals(new Team(clubs.idOf(homeClub), homeNumber), match.home());
        assertEquals(new Team(clubs.idOf(awayClub), awayNumber), match.away());
    }

    private static LocalDate date(int day, String month, int year) {
        return LocalDate.of(year, Month.valueOf(month.toUpperCase(Locale.ROOT)), day);
    }
}
