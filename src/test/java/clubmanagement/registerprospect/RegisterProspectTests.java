package clubmanagement.registerprospect;

import static clubmanagement.domain.club.RelationshipStatus.*;
import clubmanagement.registerlicense.RegisterLicense;
import clubmanagement.domain.member.vo.FfeLicenseType;
import clubmanagement.domain.member.vo.FfeId;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import clubmanagement.domain.club.Club;
import clubmanagement.domain.club.vo.ClubId;
import clubmanagement.domain.club.vo.PostalAddress;
import clubmanagement.domain.commune.CommuneCode;
import clubmanagement.domain.exceptions.UnknownClub;
import clubmanagement.domain.club.vo.Season;
import clubmanagement.domain.person.Person;
import clubmanagement.domain.person.vo.PersonId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import clubmanagement.ports.InMemoryClubRelationshipRepository;
import clubmanagement.ports.InMemoryClubRepository;
import clubmanagement.ports.InMemoryPersonRepository;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RegisterProspectTests {
    private final PersonId personId = new PersonId(UUID.fromString("00000000-0000-0000-0000-000000000001"));
    private final ClubId clubId = new ClubId(UUID.fromString("00000000-0000-0000-0000-000000000002"));
    private final Season season = new Season(2026, 2027);
    private final InMemoryPersonRepository people = new InMemoryPersonRepository();
    private final InMemoryClubRelationshipRepository relationships = new InMemoryClubRelationshipRepository();
    private final InMemoryClubRepository clubs = new InMemoryClubRepository();

    @BeforeEach
    void theClubIsKnown() {
        clubs.save(club(clubId));
    }

    @Test
    void should_save_the_person_and_the_prospect_relationship() {
        RegisterProspect register = new RegisterProspect(people, relationships, clubs, season, () -> personId);

        PersonId registeredId = register.registerNewProspect(clubId, "Camille", "Martin", "camille@example.org");

        assertEquals(personId, registeredId);
        Person person = people.find(registeredId).orElseThrow();
        assertEquals("Camille", person.firstName());
        assertEquals("Martin", person.lastName());
        assertEquals("camille@example.org", person.email().orElseThrow());
        assertEquals(PROSPECT, relationships.find(registeredId, clubId).orElseThrow().status());
    }
    @Test
    void should_register_the_same_person_as_a_prospect_of_another_club() {
        RegisterProspect register = new RegisterProspect(people, relationships, clubs, season, () -> personId);
        register.registerNewProspect(clubId, "Camille", "Martin", "camille@example.org");
        ClubId anotherClub = new ClubId(UUID.fromString("00000000-0000-0000-0000-000000000003"));

        register.registerKnownPersonAsProspect(personId, anotherClub);

        assertEquals(PROSPECT, relationships.find(personId, clubId).orElseThrow().status());
        assertEquals(PROSPECT, relationships.find(personId, anotherClub).orElseThrow().status());
        assertEquals("Camille", people.find(personId).orElseThrow().firstName());
    }
    @ParameterizedTest
    @EnumSource(FfeLicenseType.class)
    void should_reject_a_licensed_person_as_a_prospect_in_any_club(FfeLicenseType type) {
        RegisterProspect register = new RegisterProspect(people, relationships, clubs, season, () -> personId);
        register.registerNewProspect(clubId, "Camille", "Martin", "camille@example.org");
        new RegisterLicense(people, relationships, season).registerFirstLicenseOf(personId, clubId, new FfeId("A12345"), type);
        ClubId anotherClub = new ClubId(UUID.fromString("00000000-0000-0000-0000-000000000003"));

        assertThrows(IllegalStateException.class, () -> register.registerKnownPersonAsProspect(personId, clubId));
        assertThrows(IllegalStateException.class, () -> register.registerKnownPersonAsProspect(personId, anotherClub));

        assertEquals(MEMBER, relationships.find(personId, clubId).orElseThrow().status());
        assertEquals(type, relationships.find(personId, clubId).orElseThrow().license(season).orElseThrow());
        assertTrue(relationships.find(personId, anotherClub).isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void a_prospect_without_a_last_name_is_refused_and_not_recorded(String missing) {
        RegisterProspect register = new RegisterProspect(people, relationships, clubs, season, () -> personId);

        assertThrows(IllegalArgumentException.class,
                () -> register.registerNewProspect(clubId, "Camille", missing, null));

        assertNothingIsRecorded();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void a_prospect_without_a_first_name_is_refused_and_not_recorded(String missing) {
        RegisterProspect register = new RegisterProspect(people, relationships, clubs, season, () -> personId);

        assertThrows(IllegalArgumentException.class,
                () -> register.registerNewProspect(clubId, missing, "Martin", null));

        assertNothingIsRecorded();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " "})
    void a_prospect_is_refused_when_their_email_is_given_but_blank(String blank) {
        RegisterProspect register = new RegisterProspect(people, relationships, clubs, season, () -> personId);

        assertThrows(IllegalArgumentException.class,
                () -> register.registerNewProspect(clubId, "Camille", "Martin", blank));

        assertNothingIsRecorded();
    }

    @Test
    void a_prospect_can_be_registered_without_an_email() {
        RegisterProspect register = new RegisterProspect(people, relationships, clubs, season, () -> personId);

        register.registerNewProspect(clubId, "Camille", "Martin", null);

        assertEquals(Optional.empty(), people.find(personId).orElseThrow().email());
        assertEquals(PROSPECT, relationships.find(personId, clubId).orElseThrow().status());
    }

    @Test
    void a_prospect_of_a_club_the_application_does_not_know_is_refused_and_not_recorded() {
        RegisterProspect register = new RegisterProspect(people, relationships, clubs, season, () -> personId);
        ClubId unknown = new ClubId(UUID.fromString("00000000-0000-0000-0000-000000000099"));

        assertThrows(UnknownClub.class, () -> register.registerNewProspect(unknown, "Camille", "Martin", null));

        assertTrue(people.find(personId).isEmpty());
        assertTrue(relationships.find(personId, unknown).isEmpty());
    }

    private static Club club(ClubId id) {
        PostalAddress address = new PostalAddress("12 rue des Échecs", "45000", "Orléans");
        return new Club(id, "U.S. Orléans.Echecs", new CommuneCode("45234"), address, address);
    }

    private void assertNothingIsRecorded() {
        assertTrue(people.find(personId).isEmpty());
        assertTrue(relationships.find(personId, clubId).isEmpty());
    }
}
