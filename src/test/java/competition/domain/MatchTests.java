package competition.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MatchTests {
    private static final Team CAVALIERS = new Team(new ClubId(new UUID(1, 1)), 1);
    private static final Team PITHIVIERS = new Team(new ClubId(new UUID(1, 5)), 1);
    private static final Player DURAND = new Player(new FfeId("DEMOJ103"), "Bastien Durand", Optional.of(2092));
    private static final Player MOREAU = new Player(new FfeId("DEMOJ509"), "Hugo Moreau", Optional.of(2313));
    private final Match match = new Match(new MatchId(new UUID(2, 1)), new CompetitionId(new UUID(0, 1)), 1,
            LocalDate.of(2026, 10, 11), CAVALIERS, PITHIVIERS);

    @Test
    void should_give_White_to_the_player_of_the_team_that_receives_on_an_odd_board() {
        match.recordResult(1, DURAND, MOREAU, GameResult.BLACK_WINS);

        assertEquals(List.of(new BoardResult(1, DURAND, MOREAU, GameResult.BLACK_WINS)), match.results());
    }

    @Test
    void should_give_White_to_the_player_of_the_team_that_visits_on_an_even_board() {
        match.recordResult(2, DURAND, MOREAU, GameResult.DRAW);

        assertEquals(List.of(new BoardResult(2, MOREAU, DURAND, GameResult.DRAW)), match.results());
    }

    @Test
    void should_show_the_results_in_the_order_of_the_boards() {
        match.recordResult(3, DURAND, MOREAU, GameResult.WHITE_WINS);
        match.recordResult(1, MOREAU, DURAND, GameResult.DRAW);

        assertEquals(List.of(1, 3), match.results().stream().map(BoardResult::board).toList());
    }

    @Test
    void should_keep_the_results_a_reconstituted_match_already_has() {
        BoardResult recorded = new BoardResult(2, MOREAU, DURAND, GameResult.DRAW);

        Match reconstituted = Match.reconstitute(new MatchId(new UUID(2, 1)), new CompetitionId(new UUID(0, 1)), 1,
                LocalDate.of(2026, 10, 11), CAVALIERS, PITHIVIERS, List.of(recorded));

        assertEquals(List.of(recorded), reconstituted.results());
    }
}
