package competition.clubmanagement;

import clubmanagement.domain.club.Club;
import clubmanagement.domain.club.vo.CommitteeCode;
import clubmanagement.domain.club.vo.FfeClubId;
import clubmanagement.domain.club.vo.PostalAddress;
import clubmanagement.domain.commune.CommuneCode;
import clubmanagement.ports.InMemoryClubRepository;
import competition.domain.ClubId;
import competition.ports.UnknownClub;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ClubNamesFromClubManagementTests {
    private static final PostalAddress ADDRESS = new PostalAddress("12 rue des Échecs", "45000", "Orléans");
    private final InMemoryClubRepository clubs = new InMemoryClubRepository();
    private final ClubNamesFromClubManagement names = new ClubNamesFromClubManagement(clubs);

    @Test
    void should_give_the_name_of_a_club_that_club_management_keeps() {
        UUID id = new UUID(1, 1);
        clubs.save(new Club(new clubmanagement.domain.club.vo.ClubId(id), "Les Cavaliers de la Loire", true,
                new CommitteeCode("45"), new FfeClubId("DEMO01"), new CommuneCode("45234"), ADDRESS, ADDRESS));

        assertEquals("Les Cavaliers de la Loire", names.nameOf(new ClubId(id)));
    }

    @Test
    void should_refuse_to_name_a_club_that_club_management_does_not_keep() {
        ClubId unknown = new ClubId(new UUID(1, 9));

        UnknownClub refusal = assertThrows(UnknownClub.class, () -> names.nameOf(unknown));

        assertEquals(unknown, refusal.club());
    }
}
