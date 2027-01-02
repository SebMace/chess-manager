package clubmanagement.prospectsofclub;

import clubmanagement.domain.club.vo.ClubId;
import clubmanagement.ports.ClubProspect;
import clubmanagement.ports.ClubProspects;

import java.util.List;

/** The persons interested in a club who have no license yet; a club sees only its own. */
public class ProspectsOfClub {
    private final ClubProspects prospects;

    public ProspectsOfClub(ClubProspects prospects) {
        this.prospects = prospects;
    }

    public List<ClubProspect> prospectsOf(ClubId club) {
        return prospects.ofClub(club);
    }
}
