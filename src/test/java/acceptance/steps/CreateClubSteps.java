package acceptance.steps;

import acceptance.support.CreatedClubs;
import clubmanagement.createclub.CommuneNotInCommitteeDepartment;
import clubmanagement.clubsofcommittee.ClubOfCommittee;
import clubmanagement.clubsofcommittee.ClubsOfCommittee;
import clubmanagement.communesofcommittee.CommunesOfCommittee;
import clubmanagement.createclub.CreateClub;
import clubmanagement.createclub.FfeClubIdAlreadyUsed;
import clubmanagement.ports.InMemoryClubRepository;
import clubmanagement.ports.InMemoryCommunes;
import clubmanagement.domain.club.Club;
import clubmanagement.domain.club.vo.ClubId;
import clubmanagement.domain.club.vo.CommitteeCode;
import clubmanagement.domain.club.vo.FfeClubId;
import clubmanagement.domain.club.vo.PostalAddress;
import clubmanagement.domain.commune.Commune;
import clubmanagement.domain.commune.CommuneCode;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class CreateClubSteps {
    private static final Map<String, CommitteeCode> COMMITTEES = Map.of(
            "Loiret", new CommitteeCode("45"),
            "Mayenne", new CommitteeCode("53"));
    private static final Map<String, CommuneCode> COMMUNES = Map.of(
            "Orléans", InMemoryCommunes.ORLEANS.code(),
            "Olivet", InMemoryCommunes.OLIVET.code(),
            "Montargis", InMemoryCommunes.MONTARGIS.code(),
            "Saint-Pryvé-Saint-Mesmin", InMemoryCommunes.SAINT_PRYVE_SAINT_MESMIN.code(),
            "Olivet (Mayenne)", InMemoryCommunes.OLIVET_IN_MAYENNE.code());
    private final InMemoryClubRepository clubs;
    private final InMemoryCommunes communes = new InMemoryCommunes();
    private final CreateClub createClub;
    private long createdClubCount;
    private final CreatedClubs createdClubs;
    private final Map<String, CommitteeCode> committees = new HashMap<>();
    private final Map<String, RuntimeException> refusals = new HashMap<>();
    private List<Commune> offeredCommunes = List.of();
    private List<ClubOfCommittee> consultedClubs = List.of();

    /** PicoContainer gives the same clubs to the steps of the other slices of the scenario. */
    public CreateClubSteps(CreatedClubs createdClubs, InMemoryClubRepository clubs) {
        this.createdClubs = createdClubs;
        this.clubs = clubs;
        this.createClub = new CreateClub(clubs, communes, this::nextClubId);
    }

    @Given("{string} is a departmental committee of the FFE")
    public void departmentalCommittee(String name) { committees.put(name, COMMITTEES.get(name)); }

    @When("an administrator creates the club {string} with:")
    public void createClubWith(String name, DataTable information) {
        Map<String, String> club = information.asMap();
        String ffeIdentifier = club.get("FFE identifier");
        try {
            createdClubs.add(name, createClub.execute(name,
                    committees.get(club.get("departmental committee")),
                    ffeIdentifier == null ? null : new FfeClubId(ffeIdentifier),
                    commune(club.get("commune")),
                    registeredOffice(club),
                    playingVenue(club)));
        } catch (IllegalArgumentException | FfeClubIdAlreadyUsed | CommuneNotInCommitteeDepartment refusal) {
            refusals.put(name, refusal);
        }
    }

    @Given("an administrator has created the club {string} with:")
    public void clubCreated(String name, DataTable information) {
        Map<String, String> club = information.asMap();
        createdClubs.add(name, createClub.execute(name, committees.get(club.get("departmental committee")),
                new FfeClubId(club.get("FFE identifier")), commune(club.get("commune")), registeredOffice(club), playingVenue(club)));
    }

    /** The scenario does not care about the club's information: it gets that of a valid club of Orléans, in the Loiret. */
    @Given("an administrator has created the club {string}")
    public void clubCreatedWhoseDetailsDoNotMatter(String name) {
        PostalAddress registeredOffice = new PostalAddress("12 rue des Échecs", "45000", "Orléans");
        createdClubs.add(name, createClub.execute(name, COMMITTEES.get("Loiret"),
                new FfeClubId("G45%03d".formatted(createdClubCount + 1)),
                COMMUNES.get("Orléans"), registeredOffice, registeredOffice));
    }

    @When("an administrator looks for the communes of a club of the departmental committee {string}")
    public void lookForCommunes(String committee) {
        offeredCommunes = new CommunesOfCommittee(communes).execute(committees.get(committee));
    }

    @When("an administrator consults the clubs of the departmental committee {string}")
    public void consultClubs(String committee) {
        consultedClubs = new ClubsOfCommittee(clubs, communes).execute(committees.get(committee));
    }

    @Then("the administrator is shown the club {string}")
    public void clubShown(String name) {
        assertTrue(consultedClubs.stream().anyMatch(club -> club.name().equals(name)));
    }

    @Then("the administrator is shown the club {string} located in {string} with the FFE identifier {string}")
    public void clubShownWithItsCommuneAndFfeIdentifier(String name, String commune, String ffeIdentifier) {
        assertTrue(consultedClubs.contains(new ClubOfCommittee(createdClubs.idOf(name).orElseThrow(), name, commune, new FfeClubId(ffeIdentifier))));
    }

    @Then("the administrator is shown the clubs in this order:")
    public void clubsShownInOrder(List<String> names) {
        assertEquals(names, consultedClubs.stream().map(ClubOfCommittee::name).toList());
    }

    @Then("the administrator is told that no club is managed by the application in this committee")
    public void noClubShown() {
        assertTrue(consultedClubs.isEmpty());
    }

    @Then("the administrator is not shown the club {string}")
    public void clubNotShown(String name) {
        assertTrue(consultedClubs.stream().noneMatch(club -> club.name().equals(name)));
    }

    @Then("the administrator is offered the commune {string}")
    public void communeOffered(String commune) {
        assertTrue(offeredCommunes.stream().anyMatch(offered -> offered.code().equals(commune(commune))));
    }

    @Then("the administrator is not offered the commune {string}")
    public void communeNotOffered(String commune) {
        assertTrue(offeredCommunes.stream().noneMatch(offered -> offered.code().equals(commune(commune))));
    }

    @Then("the administrator is told that the FFE identifier {string} is already used")
    public void ffeIdentifierAlreadyUsed(String ffeIdentifier) {
        FfeClubIdAlreadyUsed refusal = assertInstanceOf(FfeClubIdAlreadyUsed.class, refusals.values().iterator().next());
        assertEquals(new FfeClubId(ffeIdentifier), refusal.ffeClubId());
    }

    @Then("the club {string} is not created")
    public void clubIsNotCreated(String name) {
        assertNotNull(refusals.get(name), "the creation should have been refused");
        assertTrue(createdClubs.idOf(name).isEmpty());
    }

    @Then("the FFE identifier of {string} is {string}")
    public void clubFfeIdentifier(String name, String ffeIdentifier) {
        assertEquals(Optional.of(new FfeClubId(ffeIdentifier)), createdClub(name).ffeClubId());
    }

    @Then("the commune of {string} is {string}")
    public void clubCommune(String name, String commune) {
        assertEquals(commune(commune), createdClub(name).commune());
    }

    @Then("the registered office of {string} is:")
    public void clubRegisteredOffice(String name, DataTable address) {
        Map<String, String> office = address.asMap();
        assertEquals(new PostalAddress(office.get("street"), office.get("postcode"), office.get("town")),
                createdClub(name).registeredOffice());
    }

    @Then("the playing venue of {string} is:")
    public void clubPlayingVenue(String name, DataTable address) {
        Map<String, String> venue = address.asMap();
        assertEquals(new PostalAddress(venue.get("street"), venue.get("postcode"), venue.get("town")),
                createdClub(name).playingVenue());
    }

    private static PostalAddress playingVenue(Map<String, String> club) {
        if ("at the registered office".equals(club.get("playing venue"))) return registeredOffice(club);
        String street = club.get("playing venue street");
        return street == null ? null : new PostalAddress(street,
                club.get("playing venue postcode"), club.get("playing venue town"));
    }

    private static PostalAddress registeredOffice(Map<String, String> club) {
        String street = club.get("registered office street");
        return street == null ? null : new PostalAddress(street,
                club.get("registered office postcode"), club.get("registered office town"));
    }

    private static CommuneCode commune(String name) {
        return name == null ? null : COMMUNES.get(name);
    }

    private ClubId nextClubId() { return new ClubId(new UUID(0, ++createdClubCount)); }

    private Club createdClub(String name) { return clubs.find(createdClubs.idOf(name).orElseThrow()).orElseThrow(); }

    @Then("{string} belongs to the departmental committee {string}")
    public void clubBelongsToCommittee(String name, String committee) {
        Club club = clubs.find(createdClubs.idOf(name).orElseThrow()).orElseThrow();
        assertEquals(Optional.of(committees.get(committee)), club.committee());
    }

    @Then("{string} is a club managed by the application")
    public void clubIsManaged(String name) {
        Club club = clubs.find(createdClubs.idOf(name).orElseThrow()).orElseThrow();
        assertEquals(name, club.name());
        assertTrue(club.managedByApplication());
    }
}
