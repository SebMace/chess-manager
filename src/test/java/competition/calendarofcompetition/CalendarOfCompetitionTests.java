package competition.calendarofcompetition;

import competition.domain.ClubId;
import competition.domain.CompetitionId;
import competition.domain.Match;
import competition.domain.MatchId;
import competition.domain.Team;
import competition.ports.InMemoryMatchRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CalendarOfCompetitionTests {
    private static final CompetitionId NATIONALE_4 = new CompetitionId(new UUID(0, 1));
    private static final ClubId CAVALIERS = new ClubId(new UUID(1, 1));
    private static final ClubId PITHIVIERS = new ClubId(new UUID(1, 5));
    private static final Map<ClubId, String> NAMES = Map.of(
            CAVALIERS, "Les Cavaliers de la Loire",
            PITHIVIERS, "Pithiviers Roque Club");
    private final InMemoryMatchRepository matches = new InMemoryMatchRepository();
    private final CalendarOfCompetition calendar = new CalendarOfCompetition(matches, NAMES::get);

    @Test
    void should_show_no_round_for_a_competition_without_match() {
        assertEquals(new Calendar(List.of()), calendar.calendarOfCompetition(NATIONALE_4));
    }
}
