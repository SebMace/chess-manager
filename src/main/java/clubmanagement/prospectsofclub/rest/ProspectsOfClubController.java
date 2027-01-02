package clubmanagement.prospectsofclub.rest;

import clubmanagement.domain.club.vo.ClubId;
import clubmanagement.ports.ClubProspect;
import clubmanagement.prospectsofclub.ProspectsOfClub;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class ProspectsOfClubController {
    private final ProspectsOfClub prospectsOfClub;

    public ProspectsOfClubController(ProspectsOfClub prospectsOfClub) {
        this.prospectsOfClub = prospectsOfClub;
    }

    @GetMapping("/clubs/{club}/prospects")
    public List<ProspectResponse> of(@PathVariable UUID club) {
        return prospectsOfClub.prospectsOf(new ClubId(club)).stream().map(ProspectResponse::of).toList();
    }

    /** The email is null when the prospect gave none. */
    public record ProspectResponse(String firstName, String lastName, String email) {
        static ProspectResponse of(ClubProspect prospect) {
            return new ProspectResponse(prospect.firstName(), prospect.lastName(), prospect.email().orElse(null));
        }
    }
}
