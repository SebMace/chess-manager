package competition.schedulematch;

import competition.domain.ClubId;
import competition.domain.CompetitionId;
import competition.domain.Match;
import competition.domain.MatchId;
import competition.domain.Team;
import competition.ports.InMemoryMatchRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScheduleMatchTests {
    private static final CompetitionId NATIONALE_4 = new CompetitionId(new UUID(0, 1));
    private static final Team CAVALIERS = new Team(new ClubId(new UUID(1, 1)), 1);
    private static final Team PITHIVIERS = new Team(new ClubId(new UUID(1, 5)), 1);
    private static final LocalDate FIRST_ROUND = LocalDate.of(2026, 10, 11);
    private final MatchId newId = new MatchId(new UUID(2, 1));
    private final InMemoryMatchRepository matches = new InMemoryMatchRepository();
    private final ScheduleMatch scheduleMatch = new ScheduleMatch(matches, () -> newId);

    @Test
    void should_save_the_scheduled_match_under_the_new_identifier() {
        MatchId scheduled = scheduleMatch.scheduleMatch(NATIONALE_4, 1, FIRST_ROUND, CAVALIERS, PITHIVIERS);

        assertEquals(newId, scheduled);
        assertTrue(matches.find(scheduled).isPresent());
    }

    @Test
    void should_keep_the_round_the_date_and_which_team_receives() {
        MatchId scheduled = scheduleMatch.scheduleMatch(NATIONALE_4, 3, FIRST_ROUND, CAVALIERS, PITHIVIERS);

        Match match = matches.find(scheduled).orElseThrow();

        assertEquals(NATIONALE_4, match.competition());
        assertEquals(3, match.round());
        assertEquals(FIRST_ROUND, match.date());
        assertEquals(CAVALIERS, match.home());
        assertEquals(PITHIVIERS, match.away());
    }
}
