package competition.ports;

import competition.domain.ClubId;
import competition.domain.CompetitionId;
import competition.domain.Match;
import competition.domain.MatchId;
import competition.domain.Team;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** What every MatchRepository promises; each implementation runs these tests against itself. */
public abstract class MatchRepositoryContract {

    protected abstract MatchRepository matches();

    @Test
    void should_not_find_a_match_that_was_never_saved() {
        MatchRepository matches = matches();

        assertEquals(Optional.empty(), matches.find(new MatchId(new UUID(2, 1))));
    }
}
