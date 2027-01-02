package infrastructure;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** What this installation offers, for the screens to propose nothing else. */
@RestController
class FeaturesController {
    private final boolean clubsAndCompetitions;

    FeaturesController(@Value("${chess-manager.clubs-and-competitions:true}") boolean clubsAndCompetitions) {
        this.clubsAndCompetitions = clubsAndCompetitions;
    }

    @GetMapping("/features")
    Features features() {
        return new Features(clubsAndCompetitions);
    }

    record Features(boolean clubsAndCompetitions) {
    }
}
