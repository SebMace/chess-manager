package competition.ports;

import competition.domain.Match;
import competition.domain.MatchId;

import java.util.Optional;

public interface MatchRepository {
    Optional<Match> find(MatchId matchId);
    void save(Match match);
}
