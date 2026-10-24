package competition.clubmanagement;

import clubmanagement.domain.club.vo.Season;
import clubmanagement.domain.member.vo.EloRating;
import clubmanagement.domain.member.vo.FfeLicenseType;
import clubmanagement.ports.ClubMember;
import clubmanagement.ports.ClubMembers;
import competition.domain.ClubId;
import competition.domain.FfeId;
import competition.domain.Player;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClubPlayersFromClubManagementTests {
    private static final Season SEASON = new Season(2026, 2027);
    private static final UUID CAVALIERS = new UUID(1, 1);
    private static final ClubMember DURAND = new ClubMember("Bastien", "Durand",
            new clubmanagement.domain.member.vo.FfeId("DEMOJ103"), FfeLicenseType.A,
            Optional.of(new EloRating(2092)), Optional.empty());
    private static final ClubMember UNRATED = new ClubMember("Alex", "Petit",
            new clubmanagement.domain.member.vo.FfeId("DEMOJ104"), FfeLicenseType.B, Optional.empty(), Optional.empty());
    /** The members of the club for the season of the application: another season or another club has none. */
    private final ClubMembers members = (club, season) ->
            club.clubId().equals(CAVALIERS) && season.equals(SEASON) ? List.of(DURAND, UNRATED) : List.of();
    private final ClubPlayersFromClubManagement players = new ClubPlayersFromClubManagement(members, SEASON);

    @Test
    void should_find_a_member_of_the_club_with_their_full_name_and_their_rating() {
        Optional<Player> found = players.playerOfClub(new ClubId(CAVALIERS), new FfeId("DEMOJ103"));

        assertEquals(Optional.of(new Player(new FfeId("DEMOJ103"), "Bastien Durand", Optional.of(2092))), found);
    }

    @Test
    void should_find_a_member_who_has_no_rating_without_a_rating() {
        Optional<Player> found = players.playerOfClub(new ClubId(CAVALIERS), new FfeId("DEMOJ104"));

        assertEquals(Optional.of(new Player(new FfeId("DEMOJ104"), "Alex Petit", Optional.empty())), found);
    }

    @Test
    void should_not_find_a_player_who_is_not_a_member_of_the_club() {
        assertEquals(Optional.empty(), players.playerOfClub(new ClubId(CAVALIERS), new FfeId("DEMOJ999")));
        assertEquals(Optional.empty(), players.playerOfClub(new ClubId(new UUID(1, 5)), new FfeId("DEMOJ103")));
    }
}
