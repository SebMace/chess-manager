package competition.ports;

import competition.domain.Match;
import competition.domain.MatchId;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class InMemoryMatchRepository implements MatchRepository {
    private final Map<MatchId, Match> matches = new HashMap<>();

    public Optional<Match> find(MatchId id) { return Optional.ofNullable(matches.get(id)); }

    public void save(Match match) { matches.put(match.id(), match); }
}
