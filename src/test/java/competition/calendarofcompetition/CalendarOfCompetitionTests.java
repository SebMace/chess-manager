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
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CalendarOfCompetitionTests {
    private static final CompetitionId NATIONALE_4 = new CompetitionId(new UUID(0, 1));
    private static final ClubId CAVALIERS = new ClubId(new UUID(1, 1));
    private static final ClubId ECHIQUIER_DU_VAL = new ClubId(new UUID(1, 2));
    private static final ClubId TOUR_DE_LOURY = new ClubId(new UUID(1, 3));
    private static final ClubId PITHIVIERS = new ClubId(new UUID(1, 5));
    private static final Map<ClubId, String> NAMES = Map.of(
            CAVALIERS, "Les Cavaliers de la Loire",
            ECHIQUIER_DU_VAL, "Échiquier du Val",
            TOUR_DE_LOURY, "Tour de Loury",
            PITHIVIERS, "Pithiviers Roque Club");
    private final InMemoryMatchRepository matches = new InMemoryMatchRepository();
    private final CalendarOfCompetition calendar = new CalendarOfCompetition(matches, NAMES::get);
    private int scheduled;

    @Test
    void should_show_no_round_for_a_competition_without_match() {
        assertEquals(new Calendar(List.of()), calendar.calendarOfCompetition(NATIONALE_4));
    }

    @Test
    void should_show_a_scheduled_match_as_a_round_to_be_played_with_the_names_of_the_clubs() {
        schedule(NATIONALE_4, 1, LocalDate.of(2026, 10, 11), CAVALIERS, PITHIVIERS);

        Calendar shown = calendar.calendarOfCompetition(NATIONALE_4);

        assertEquals(new Calendar(List.of(new CalendarRound(1, false, List.of(new CalendarMatch(
                LocalDate.of(2026, 10, 11),
                new CalendarTeam("Les Cavaliers de la Loire", 1),
                new CalendarTeam("Pithiviers Roque Club", 1)))))), shown);
    }

    @Test
    void should_gather_the_matches_of_a_round_in_that_round() {
        schedule(NATIONALE_4, 1, LocalDate.of(2026, 10, 11), CAVALIERS, PITHIVIERS);
        schedule(NATIONALE_4, 1, LocalDate.of(2026, 10, 11), ECHIQUIER_DU_VAL, TOUR_DE_LOURY);

        List<CalendarRound> rounds = calendar.calendarOfCompetition(NATIONALE_4).rounds();

        assertEquals(1, rounds.size());
        assertEquals(1, rounds.get(0).number());
        assertEquals(Set.of(
                new CalendarMatch(LocalDate.of(2026, 10, 11), new CalendarTeam("Les Cavaliers de la Loire", 1),
                        new CalendarTeam("Pithiviers Roque Club", 1)),
                new CalendarMatch(LocalDate.of(2026, 10, 11), new CalendarTeam("Échiquier du Val", 1),
                        new CalendarTeam("Tour de Loury", 1))), Set.copyOf(rounds.get(0).matches()));
        assertEquals(2, rounds.get(0).matches().size());
    }

    @Test
    void should_show_the_rounds_in_the_order_of_their_numbers() {
        schedule(NATIONALE_4, 3, LocalDate.of(2026, 11, 29), CAVALIERS, PITHIVIERS);
        schedule(NATIONALE_4, 1, LocalDate.of(2026, 10, 11), ECHIQUIER_DU_VAL, TOUR_DE_LOURY);
        schedule(NATIONALE_4, 2, LocalDate.of(2026, 11, 8), PITHIVIERS, TOUR_DE_LOURY);

        List<CalendarRound> rounds = calendar.calendarOfCompetition(NATIONALE_4).rounds();

        assertEquals(List.of(1, 2, 3), rounds.stream().map(CalendarRound::number).toList());
    }

    private void schedule(CompetitionId competition, int round, LocalDate date, ClubId home, ClubId away) {
        matches.save(new Match(new MatchId(new UUID(2, ++scheduled)), competition, round, date,
                new Team(home, 1), new Team(away, 1)));
    }
}
