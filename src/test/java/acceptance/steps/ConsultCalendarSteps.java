package acceptance.steps;

import acceptance.support.ClubsByName;
import acceptance.support.CreatedCompetitions;
import acceptance.support.ScheduledMatches;
import competition.calendarofcompetition.Calendar;
import competition.calendarofcompetition.CalendarMatch;
import competition.calendarofcompetition.CalendarOfCompetition;
import competition.calendarofcompetition.CalendarRound;
import competition.calendarofcompetition.CalendarTeam;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import static acceptance.support.Dates.date;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ConsultCalendarSteps {
    private final CreatedCompetitions created;
    private final ClubsByName clubs;
    private final ScheduledMatches matches;
    private Calendar calendar;

    public ConsultCalendarSteps(CreatedCompetitions created, ClubsByName clubs, ScheduledMatches matches) {
        this.created = created;
        this.clubs = clubs;
        this.matches = matches;
    }

    @When("the administrator consults the calendar of the competition {string}")
    public void theAdministratorConsultsTheCalendar(String competition) {
        calendar = new CalendarOfCompetition(matches.repository(), clubs).calendarOfCompetition(created.idOf(competition));
    }

    @Then("the administrator sees the round {int}, to be played, with a match on {int} {word} {int} in which the team {int} of the club {string} receives the team {int} of the club {string}")
    public void theAdministratorSeesTheRoundToBePlayed(int round, int day, String month, int year,
                                                       int homeNumber, String homeClub, int awayNumber, String awayClub) {
        CalendarRound seen = calendar.rounds().stream().filter(candidate -> candidate.number() == round)
                .findFirst().orElseThrow();

        assertFalse(seen.played());
        assertTrue(seen.matches().contains(new CalendarMatch(date(day, month, year),
                new CalendarTeam(homeClub, homeNumber), new CalendarTeam(awayClub, awayNumber))));
    }
}
