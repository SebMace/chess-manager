package competition.clubmanagement;

import clubmanagement.ports.ClubRepository;
import competition.domain.ClubId;
import competition.ports.ClubNames;

/** Anticorruption adapter: gives the name of a club that Club Management keeps, in the language of Competition. */
public class ClubNamesFromClubManagement implements ClubNames {
    public ClubNamesFromClubManagement(ClubRepository clubs) {
    }

    @Override
    public String nameOf(ClubId club) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
