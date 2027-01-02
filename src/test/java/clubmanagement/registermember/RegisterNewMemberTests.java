package clubmanagement.registermember;

import clubmanagement.domain.club.Club;
import clubmanagement.domain.club.vo.ClubId;
import clubmanagement.domain.club.vo.PostalAddress;
import clubmanagement.domain.club.vo.Season;
import clubmanagement.domain.commune.CommuneCode;
import clubmanagement.domain.exceptions.UnknownClub;
import clubmanagement.domain.member.vo.EloRating;
import clubmanagement.domain.member.vo.FfeId;
import clubmanagement.domain.member.vo.FfeLicenseType;
import clubmanagement.domain.member.vo.FideTitle;
import clubmanagement.domain.person.Person;
import clubmanagement.domain.person.vo.PersonId;
import clubmanagement.ports.InMemoryClubRelationshipRepository;
import clubmanagement.ports.InMemoryClubRepository;
import clubmanagement.ports.InMemoryPersonRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static clubmanagement.domain.club.RelationshipStatus.MEMBER;
import static org.junit.jupiter.api.Assertions.*;

class RegisterNewMemberTests {
    private final PersonId camilleId = new PersonId(UUID.fromString("00000000-0000-0000-0000-000000000001"));
    private final ClubId orleans = new ClubId(UUID.fromString("00000000-0000-0000-0000-000000000002"));
    private final ClubId olivet = new ClubId(UUID.fromString("00000000-0000-0000-0000-000000000003"));
    private final Season season = new Season(2026, 2027);
    private final InMemoryPersonRepository people = new InMemoryPersonRepository();
    private final InMemoryClubRelationshipRepository relationships = new InMemoryClubRelationshipRepository();
    private final InMemoryClubRepository clubs = new InMemoryClubRepository();

    @BeforeEach
    void theClubsAreKnown() {
        clubs.save(club(orleans));
        clubs.save(club(olivet));
    }

    @Test
    void a_new_member_is_recorded_as_a_person_with_their_name_and_ffe_identifier() {
        RegisterNewMember registerNewMember = new RegisterNewMember(people, relationships, clubs, season, () -> camilleId);

        PersonId newMember = registerNewMember.registerNewMember(orleans, "Camille", "Martin",
                new FfeId("K58213"), FfeLicenseType.A, Optional.empty(), Optional.empty());

        assertEquals(camilleId, newMember);
        Person camille = people.find(newMember).orElseThrow();
        assertEquals("Camille", camille.firstName());
        assertEquals("Martin", camille.lastName());
        assertEquals(Optional.of(new FfeId("K58213")), camille.ffeId());
        assertNull(camille.eloRating());
        var membership = relationships.find(newMember, orleans).orElseThrow();
        assertEquals(MEMBER, membership.status());
        assertEquals(FfeLicenseType.A, membership.license(season).orElseThrow());
    }

    @Test
    void a_new_member_can_be_registered_with_their_rating() {
        RegisterNewMember registerNewMember = new RegisterNewMember(people, relationships, clubs, season, () -> camilleId);

        PersonId newMember = registerNewMember.registerNewMember(orleans, "Camille", "Martin",
                new FfeId("K58213"), FfeLicenseType.A, Optional.of(new EloRating(1850)), Optional.empty());

        assertEquals(new EloRating(1850), people.find(newMember).orElseThrow().eloRating());
    }

    @Test
    void a_new_member_can_be_registered_with_their_fide_title() {
        RegisterNewMember registerNewMember = new RegisterNewMember(people, relationships, clubs, season, () -> camilleId);

        PersonId newMember = registerNewMember.registerNewMember(orleans, "Camille", "Martin",
                new FfeId("K58213"), FfeLicenseType.A, Optional.of(new EloRating(2310)), Optional.of(FideTitle.MF));

        assertEquals(Optional.of(FideTitle.MF), people.find(newMember).orElseThrow().fideTitle());
    }

    @Test
    void a_player_whose_ffe_identifier_is_already_known_is_refused_even_in_another_club() {
        new RegisterNewMember(people, relationships, clubs, season, () -> camilleId).registerNewMember(orleans,
                "Camille", "Martin", new FfeId("K58213"), FfeLicenseType.A, Optional.empty(), Optional.empty());
        PersonId alexId = new PersonId(UUID.fromString("00000000-0000-0000-0000-000000000009"));
        RegisterNewMember registerNewMember = new RegisterNewMember(people, relationships, clubs, season, () -> alexId);

        for (ClubId club : new ClubId[]{orleans, olivet}) {
            assertThrows(FfeIdAlreadyKnown.class, () -> registerNewMember.registerNewMember(club, "Alex", "Durand",
                    new FfeId("K58213"), FfeLicenseType.B, Optional.empty(), Optional.empty()));
        }

        assertTrue(people.find(alexId).isEmpty());
        assertEquals("Camille", people.find(camilleId).orElseThrow().firstName());
        assertEquals(Optional.of(FfeLicenseType.A), relationships.find(camilleId, orleans).orElseThrow().license(season));
    }

    @Test
    void a_member_of_a_club_the_application_does_not_know_is_refused_and_not_recorded() {
        RegisterNewMember registerNewMember = new RegisterNewMember(people, relationships, clubs, season, () -> camilleId);
        ClubId unknown = new ClubId(UUID.fromString("00000000-0000-0000-0000-000000000099"));

        assertThrows(UnknownClub.class, () -> registerNewMember.registerNewMember(unknown, "Camille", "Martin",
                new FfeId("K58213"), FfeLicenseType.A, Optional.empty(), Optional.empty()));

        assertTrue(people.find(camilleId).isEmpty());
    }

    private static Club club(ClubId id) {
        PostalAddress address = new PostalAddress("12 rue des Échecs", "45000", "Orléans");
        return new Club(id, "Cercle fictif", new CommuneCode("45234"), address, address);
    }
}
