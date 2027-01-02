package clubmanagement.domain.exceptions;

import clubmanagement.domain.club.vo.ClubId;

public class UnknownClub extends RuntimeException {
    public UnknownClub(ClubId clubId) {
        super("The application does not know the club " + clubId.clubId());
    }
}
