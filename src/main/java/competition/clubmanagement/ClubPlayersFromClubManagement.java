package competition.clubmanagement;

import clubmanagement.domain.club.vo.Season;
import clubmanagement.domain.member.vo.EloRating;
import clubmanagement.ports.ClubMember;
import clubmanagement.ports.ClubMembers;
import competition.domain.ClubId;
import competition.domain.FfeId;
import competition.domain.Player;
import competition.ports.ClubPlayers;

import java.util.Optional;

/** Anticorruption adapter: gives a member of a club of Club Management as a player, in the language of Competition. */
public class ClubPlayersFromClubManagement implements ClubPlayers {
    private final ClubMembers members;
    private final Season currentSeason;

    public ClubPlayersFromClubManagement(ClubMembers members, Season currentSeason) {
        this.members = members;
        this.currentSeason = currentSeason;
    }

    @Override
    public Optional<Player> playerOfClub(ClubId club, FfeId ffeId) {
        return members.ofClub(new clubmanagement.domain.club.vo.ClubId(club.clubId()), currentSeason).stream()
                .filter(member -> member.ffeId().value().equals(ffeId.value()))
                .map(ClubPlayersFromClubManagement::player)
                .findFirst();
    }

    private static Player player(ClubMember member) {
        return new Player(new FfeId(member.ffeId().value()), member.firstName() + " " + member.lastName(),
                member.rating().map(EloRating::rating));
    }
}
