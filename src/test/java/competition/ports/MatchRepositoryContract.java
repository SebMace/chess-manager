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

    /** An implementation that keeps the link between a match and its competition needs the competition to exist. */
    protected void theCompetitionExists(CompetitionId competition) {
    }

    @Test
    void should_not_find_a_match_that_was_never_saved() {
        MatchRepository matches = matches();

        assertEquals(Optional.empty(), matches.find(new MatchId(new UUID(2, 1))));
    }

    @Test
    void should_find_a_saved_match_with_its_state() {
        MatchRepository matches = matches();
        MatchId id = new MatchId(new UUID(2, 2));
        CompetitionId competition = new CompetitionId(new UUID(0, 21));
        Team home = new Team(new ClubId(new UUID(1, 1)), 2);
        Team away = new Team(new ClubId(new UUID(1, 5)), 1);
        theCompetitionExists(competition);
        matches.save(new Match(id, competition, 4, LocalDate.of(2026, 11, 29), home, away));

        Match found = matches.find(id).orElseThrow();

        assertEquals(id, found.id());
        assertEquals(competition, found.competition());
        assertEquals(4, found.round());
        assertEquals(LocalDate.of(2026, 11, 29), found.date());
        assertEquals(home, found.home());
        assertEquals(away, found.away());
    }
}
