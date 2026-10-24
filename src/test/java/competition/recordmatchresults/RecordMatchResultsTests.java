package competition.recordmatchresults;

import competition.domain.BoardResult;
import competition.domain.ClubId;
import competition.domain.CompetitionId;
import competition.domain.FfeId;
import competition.domain.GameResult;
import competition.domain.Match;
import competition.domain.MatchId;
import competition.domain.Player;
import competition.domain.Team;
import competition.ports.ClubPlayers;
import competition.ports.InMemoryMatchRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RecordMatchResultsTests {
    private static final ClubId CAVALIERS = new ClubId(new UUID(1, 1));
    private static final ClubId PITHIVIERS = new ClubId(new UUID(1, 5));
    private static final Player DURAND = new Player(new FfeId("DEMOJ103"), "Bastien Durand", Optional.of(2092));
    private static final Player FOURNIER = new Player(new FfeId("DEMOJ107"), "Fabien Fournier", Optional.of(2028));
    private static final Player MOREAU = new Player(new FfeId("DEMOJ509"), "Hugo Moreau", Optional.of(2313));
    private static final Player MOREL = new Player(new FfeId("DEMOJ506"), "Élodie Morel", Optional.of(2049));
    private static final Map<ClubId, List<Player>> MEMBERS = Map.of(
            CAVALIERS, List.of(DURAND, FOURNIER),
            PITHIVIERS, List.of(MOREAU, MOREL));
    private static final MatchId MATCH = new MatchId(new UUID(2, 1));
    /** The results of the match each time it is saved: the fake keeps one instance, which would hide a missing save. */
    private final List<List<BoardResult>> resultsAtEachSave = new ArrayList<>();
    private final InMemoryMatchRepository matches = new InMemoryMatchRepository() {
        @Override
        public void save(Match match) {
            super.save(match);
            resultsAtEachSave.add(match.results());
        }
    };
    private final ClubPlayers players = (club, ffeId) -> MEMBERS.get(club).stream()
            .filter(player -> player.ffeId().equals(ffeId)).findFirst();
    private final RecordMatchResults recordMatchResults = new RecordMatchResults(matches, players);

    @BeforeEach
    void theMatchIsScheduled() {
        matches.save(new Match(MATCH, new CompetitionId(new UUID(0, 1)), 1, LocalDate.of(2026, 10, 11),
                new Team(CAVALIERS, 1), new Team(PITHIVIERS, 1)));
    }

    @Test
    void should_record_the_result_of_a_board_with_the_players_of_both_clubs() {
        recordMatchResults.recordMatchResults(MATCH,
                List.of(new PlayedBoard(1, DURAND.ffeId(), MOREAU.ffeId(), GameResult.BLACK_WINS)));

        assertEquals(List.of(new BoardResult(1, DURAND, MOREAU, GameResult.BLACK_WINS)),
                matches.find(MATCH).orElseThrow().results());
    }

    @Test
    void should_save_the_match_with_its_results() {
        recordMatchResults.recordMatchResults(MATCH,
                List.of(new PlayedBoard(2, DURAND.ffeId(), MOREAU.ffeId(), GameResult.DRAW)));

        assertEquals(List.of(new BoardResult(2, MOREAU, DURAND, GameResult.DRAW)), resultsAtEachSave.getLast());
    }
}
