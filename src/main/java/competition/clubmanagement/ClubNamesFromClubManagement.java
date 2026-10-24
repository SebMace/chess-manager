package competition.clubmanagement;

import clubmanagement.ports.ClubRepository;
import competition.domain.ClubId;
import competition.ports.ClubNames;
import competition.ports.UnknownClub;

/** Anticorruption adapter: gives the name of a club that Club Management keeps, in the language of Competition. */
public class ClubNamesFromClubManagement implements ClubNames {
    private final ClubRepository clubs;

    public ClubNamesFromClubManagement(ClubRepository clubs) {
        this.clubs = clubs;
    }

    @Override
    public String nameOf(ClubId club) {
        return clubs.find(new clubmanagement.domain.club.vo.ClubId(club.clubId()))
                .orElseThrow(() -> new UnknownClub(club))
                .name();
    }
}
