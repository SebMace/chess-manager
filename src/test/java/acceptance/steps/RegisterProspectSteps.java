package acceptance.steps;

import acceptance.steps.RegisterMemberSteps.PlayerName;
import acceptance.support.CreatedClubs;
import clubmanagement.domain.club.vo.ClubId;
import clubmanagement.domain.club.vo.Season;
import clubmanagement.domain.exceptions.UnknownClub;
import clubmanagement.domain.person.Person;
import clubmanagement.domain.person.vo.PersonId;
import clubmanagement.ports.InMemoryClubRelationshipRepository;
import clubmanagement.ports.InMemoryClubRepository;
import clubmanagement.ports.InMemoryPersonRepository;
import clubmanagement.registerprospect.RegisterProspect;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.Optional;
import java.util.UUID;

import static clubmanagement.domain.club.RelationshipStatus.PROSPECT;
import static org.junit.jupiter.api.Assertions.*;

public class RegisterProspectSteps {
    private static final PersonId REGISTERED_PROSPECT = new PersonId(new UUID(0, 1));
    private final CreatedClubs createdClubs;
    private final InMemoryPersonRepository people = new InMemoryPersonRepository();
    private final InMemoryClubRelationshipRepository relationships = new InMemoryClubRelationshipRepository();
    private final RegisterProspect registerProspect;
    private RuntimeException refusal;

    public RegisterProspectSteps(CreatedClubs createdClubs, InMemoryClubRepository clubs) {
        this.createdClubs = createdClubs;
        this.registerProspect = new RegisterProspect(people, relationships, clubs, new Season(2026, 2027),
                () -> REGISTERED_PROSPECT);
    }

    @When("an administrator registers {player} as a prospect of {string} without an email address")
    public void registerWithoutEmail(PlayerName name, String club) {
        registerProspect.registerNewProspect(idOf(club), name.firstName(), name.lastName(), null);
    }

    @When("an administrator attempts to register {string} without a last name as a prospect of {string}")
    public void attemptWithoutLastName(String firstName, String club) {
        refusal = assertThrows(IllegalArgumentException.class,
                () -> registerProspect.registerNewProspect(idOf(club), firstName, "", null));
    }

    @When("an administrator attempts to register {player} as a prospect of a club the application does not know")
    public void attemptWithUnknownClub(PlayerName name) {
        refusal = assertThrows(RuntimeException.class, () -> registerProspect.registerNewProspect(
                new ClubId(new UUID(0, 99)), name.firstName(), name.lastName(), null));
    }

    @Then("{player} is a prospect of {string}")
    public void isAProspectOf(PlayerName name, String club) {
        Person prospect = people.find(REGISTERED_PROSPECT).orElseThrow();
        assertEquals(name, new PlayerName(prospect.firstName(), prospect.lastName()));
        assertEquals(PROSPECT, relationships.find(REGISTERED_PROSPECT, idOf(club)).orElseThrow().status());
    }

    @Then("no email address is known for {player}")
    public void noEmailIsKnown(PlayerName name) {
        assertEquals(Optional.empty(), people.find(REGISTERED_PROSPECT).orElseThrow().email());
    }

    @Then("the registration of the prospect is refused")
    public void registrationIsRefused() { assertNotNull(refusal); }

    @Then("nobody is registered as a prospect of {string}")
    public void nobodyIsRegistered(String club) {
        assertTrue(people.find(REGISTERED_PROSPECT).isEmpty());
        assertTrue(relationships.find(REGISTERED_PROSPECT, idOf(club)).isEmpty());
    }

    @Then("the administrator is told that the club of the prospect is unknown")
    public void toldThatTheClubIsUnknown() { assertInstanceOf(UnknownClub.class, refusal); }

    private ClubId idOf(String club) { return createdClubs.idOf(club).orElseThrow(); }
}
