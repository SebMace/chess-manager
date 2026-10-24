package competition.ports;

import competition.domain.BoardResult;
import competition.domain.ClubId;
import competition.domain.CompetitionId;
import competition.domain.FfeId;
import competition.domain.GameResult;
import competition.domain.Match;
import competition.domain.MatchId;
import competition.domain.Player;
import competition.domain.Team;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** What every MatchRepository promises; each implementation runs these tests against itself. */
public abstract class MatchRepositoryContract {
    private static final Player DURAND = new Player(new FfeId("DEMOJ103"), "Bastien Durand", Optional.of(2092));
    private static final Player UNRATED = new Player(new FfeId("DEMOJ104"), "Alex Petit-Élève", Optional.empty());
    private static final Player MOREAU = new Player(new FfeId("DEMOJ509"), "Hugo Moreau", Optional.of(2313));
    private static final Player MOREL = new Player(new FfeId("DEMOJ506"), "Élodie Morel", Optional.of(2049));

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
    void should_find_only_the_saved_matches_of_the_given_competition() {
        MatchRepository matches = matches();
        CompetitionId nationale4 = new CompetitionId(new UUID(0, 31));
        CompetitionId regionale1 = new CompetitionId(new UUID(0, 32));
        theCompetitionExists(nationale4);
        theCompetitionExists(regionale1);
        MatchId inRound1 = new MatchId(new UUID(2, 3));
        MatchId inRound2 = new MatchId(new UUID(2, 4));
        MatchId elsewhere = new MatchId(new UUID(2, 5));
        Team home = new Team(new ClubId(new UUID(1, 1)), 1);
        Team away = new Team(new ClubId(new UUID(1, 5)), 1);
        matches.save(new Match(inRound1, nationale4, 1, LocalDate.of(2026, 10, 11), home, away));
        matches.save(new Match(inRound2, nationale4, 2, LocalDate.of(2026, 11, 8), away, home));
        matches.save(new Match(elsewhere, regionale1, 1, LocalDate.of(2026, 10, 11), home, away));

        List<MatchId> found = matches.inCompetition(nationale4).stream().map(Match::id).toList();

        assertEquals(Set.of(inRound1, inRound2), Set.copyOf(found));
        assertEquals(2, found.size());
    }

    @Test
    void should_find_the_results_of_a_saved_match() {
        MatchRepository matches = matches();
        MatchId id = new MatchId(new UUID(2, 6));
        CompetitionId competition = new CompetitionId(new UUID(0, 41));
        theCompetitionExists(competition);
        Match match = new Match(id, competition, 1, LocalDate.of(2026, 10, 11),
                new Team(new ClubId(new UUID(1, 1)), 1), new Team(new ClubId(new UUID(1, 5)), 1));
        match.recordResult(1, DURAND, MOREAU, GameResult.BLACK_WINS);
        match.recordResult(2, UNRATED, MOREL, GameResult.DRAW);
        matches.save(match);

        List<BoardResult> results = matches.find(id).orElseThrow().results();

        assertEquals(List.of(
                new BoardResult(1, DURAND, MOREAU, GameResult.BLACK_WINS),
                new BoardResult(2, MOREL, UNRATED, GameResult.DRAW)), results);
    }

    @Test
    void should_save_again_a_match_whose_results_were_recorded_in_two_steps() {
        MatchRepository matches = matches();
        MatchId id = new MatchId(new UUID(2, 7));
        CompetitionId competition = new CompetitionId(new UUID(0, 42));
        theCompetitionExists(competition);
        Match match = new Match(id, competition, 1, LocalDate.of(2026, 10, 11),
                new Team(new ClubId(new UUID(1, 1)), 1), new Team(new ClubId(new UUID(1, 5)), 1));
        match.recordResult(1, DURAND, MOREAU, GameResult.BLACK_WINS);
        matches.save(match);
        Match saved = matches.find(id).orElseThrow();
        saved.recordResult(2, UNRATED, MOREL, GameResult.DRAW);

        matches.save(saved);

        assertEquals(List.of(
                new BoardResult(1, DURAND, MOREAU, GameResult.BLACK_WINS),
                new BoardResult(2, MOREL, UNRATED, GameResult.DRAW)), matches.find(id).orElseThrow().results());
    }

    @Test
    void should_find_the_results_of_the_matches_of_a_competition() {
        MatchRepository matches = matches();
        CompetitionId competition = new CompetitionId(new UUID(0, 43));
        theCompetitionExists(competition);
        Team cavaliers = new Team(new ClubId(new UUID(1, 1)), 1);
        Team pithiviers = new Team(new ClubId(new UUID(1, 5)), 1);
        MatchId inRound1 = new MatchId(new UUID(2, 8));
        MatchId inRound2 = new MatchId(new UUID(2, 9));
        Match first = new Match(inRound1, competition, 1, LocalDate.of(2026, 10, 11), cavaliers, pithiviers);
        first.recordResult(1, DURAND, MOREAU, GameResult.BLACK_WINS);
        Match second = new Match(inRound2, competition, 2, LocalDate.of(2026, 11, 8), pithiviers, cavaliers);
        second.recordResult(2, MOREL, UNRATED, GameResult.DRAW);
        second.recordResult(3, MOREAU, DURAND, GameResult.WHITE_WINS);
        matches.save(first);
        matches.save(second);

        Map<MatchId, List<BoardResult>> results = matches.inCompetition(competition).stream()
                .collect(Collectors.toMap(Match::id, Match::results));

        assertEquals(Map.of(inRound1, first.results(), inRound2, second.results()), results);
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
