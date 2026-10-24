package competition.ports;

import competition.domain.ClubId;

/** The club that was asked for is not one that the application keeps: a team refers to a club that is gone. */
public class UnknownClub extends RuntimeException {
    private final ClubId club;

    public UnknownClub(ClubId club) {
        super("No club is kept under the identifier " + club.clubId());
        this.club = club;
    }

    public ClubId club() { return club; }
}
