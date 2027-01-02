package acceptance.steps;

import acceptance.support.CreatedClubs;
import clubmanagement.domain.club.ClubRelationship;
import clubmanagement.domain.club.vo.Season;
import clubmanagement.domain.member.vo.FfeId;
import clubmanagement.domain.member.vo.FfeLicenseType;
import clubmanagement.domain.person.Person;
import clubmanagement.domain.person.vo.PersonId;
import clubmanagement.ports.InMemoryClubRelationshipRepository;
import clubmanagement.ports.InMemoryClubRepository;
import clubmanagement.ports.InMemoryPersonRepository;
import clubmanagement.registermember.FfeIdAlreadyKnown;
import clubmanagement.registermember.RegisterNewMember;
import io.cucumber.java.ParameterType;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.Optional;
import java.util.UUID;

import static clubmanagement.domain.club.RelationshipStatus.MEMBER;
import static org.junit.jupiter.api.Assertions.*;

public class RegisterMemberSteps {
    private static final PersonId REGISTERED_PLAYER_ID = new PersonId(new UUID(0, 1));
    private static final PersonId REFUSED_PLAYER_ID = new PersonId(new UUID(0, 2));
    private final CreatedClubs createdClubs;
    private final InMemoryClubRepository clubs;
    private final InMemoryPersonRepository people = new InMemoryPersonRepository();
    private final InMemoryClubRelationshipRepository relationships = new InMemoryClubRelationshipRepository();
    /** The player is found again by the identity the registration gave, never by their name. */
    private PersonId registeredPlayer;
    private RuntimeException refusal;

    public RegisterMemberSteps(CreatedClubs createdClubs, InMemoryClubRepository clubs) {
        this.createdClubs = createdClubs;
        this.clubs = clubs;
    }

    /** A player's first and last name, as the administrator gives them: never used to find the player again. */
    record PlayerName(String firstName, String lastName) {}

    @ParameterType("([A-Z][\\p{L}-]*) ([A-Z][\\p{L}-]*)")
    public PlayerName player(String firstName, String lastName) { return new PlayerName(firstName, lastName); }

    @When("an administrator registers {player}, whose FFE identifier is {string}, as a member of {string} for the {int}-{int} season with a/an {word} license")
    public void administratorRegistersANewMember(PlayerName name, String ffeIdentifier,
                                                 String clubName, int yearBegin, int yearEnd, String licenseType) {
        RegisterNewMember registerNewMember = new RegisterNewMember(people, relationships, clubs, new Season(yearBegin, yearEnd),
                () -> REGISTERED_PLAYER_ID);
        registeredPlayer = registerNewMember.registerNewMember(createdClubs.idOf(clubName).orElseThrow(),
                name.firstName(), name.lastName(), new FfeId(ffeIdentifier), FfeLicenseType.valueOf(licenseType),
                Optional.empty(), Optional.empty());
    }

    @When("an administrator attempts to register {player} with the same FFE identifier {string} as a member of {string}")
    public void administratorAttemptsToRegisterAKnownPlayer(PlayerName name, String ffeIdentifier, String clubName) {
        RegisterNewMember registerNewMember = new RegisterNewMember(people, relationships, clubs, new Season(2026, 2027),
                () -> REFUSED_PLAYER_ID);
        refusal = assertThrows(RuntimeException.class, () -> registerNewMember.registerNewMember(
                createdClubs.idOf(clubName).orElseThrow(), name.firstName(), name.lastName(),
                new FfeId(ffeIdentifier), FfeLicenseType.A, Optional.empty(), Optional.empty()));
    }

    @Then("the administrator is told that a player is already registered with this FFE identifier")
    public void toldThatTheIdentifierIsAlreadyKnown() { assertInstanceOf(FfeIdAlreadyKnown.class, refusal); }

    @Then("{player} is not a member of {string}")
    public void isNotAMemberOf(PlayerName name, String clubName) {
        assertTrue(people.find(REFUSED_PLAYER_ID).isEmpty());
        assertTrue(relationships.find(REFUSED_PLAYER_ID, createdClubs.idOf(clubName).orElseThrow()).isEmpty());
    }

    @Then("{player} is a member of {string} for the {int}-{int} season with a/an {word} license")
    public void registeredPlayerIsMemberOfTheClubForTheSeason(PlayerName name, String clubName,
                                                             int yearBegin, int yearEnd, String licenseType) {
        assertEquals(name, registeredPlayerName());
        ClubRelationship membership = relationships.find(registeredPlayer, createdClubs.idOf(clubName).orElseThrow()).orElseThrow();
        assertEquals(MEMBER, membership.status());
        assertEquals(FfeLicenseType.valueOf(licenseType), membership.license(new Season(yearBegin, yearEnd)).orElseThrow());
    }

    @Then("the FFE identifier of {player} is {string}")
    public void ffeIdentifierOfTheRegisteredPlayerIs(PlayerName name, String ffeIdentifier) {
        assertEquals(name, registeredPlayerName());
        assertEquals(Optional.of(new FfeId(ffeIdentifier)), people.find(registeredPlayer).orElseThrow().ffeId());
    }

    private PlayerName registeredPlayerName() {
        Person player = people.find(registeredPlayer).orElseThrow();
        return new PlayerName(player.firstName(), player.lastName());
    }
}
