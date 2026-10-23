package competition.ports;

import competition.domain.CompetitionId;
import competition.domain.Match;
import competition.domain.MatchId;

import java.util.List;
import java.util.Optional;

public interface MatchRepository {
    Optional<Match> find(MatchId matchId);
    List<Match> inCompetition(CompetitionId competition);
    void save(Match match);
}
