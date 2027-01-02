package clubmanagement.ports;

import clubmanagement.domain.club.vo.ClubId;

import java.util.List;

/** Read-only: the prospects of a club join the persons and their relationship with it, which no aggregate holds. */
public interface ClubProspects {
    List<ClubProspect> ofClub(ClubId club);
}
