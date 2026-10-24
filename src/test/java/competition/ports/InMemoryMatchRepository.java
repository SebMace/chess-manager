package competition.ports;

import competition.domain.CompetitionId;
import competition.domain.Match;
import competition.domain.MatchId;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryMatchRepository implements MatchRepository {
    private final Map<MatchId, Match> matches = new LinkedHashMap<>();

    public Optional<Match> find(MatchId id) { return Optional.ofNullable(matches.get(id)); }

    public List<Match> inCompetition(CompetitionId competition) {
        return matches.values().stream().filter(match -> match.competition().equals(competition)).toList();
    }

    public void save(Match match) { matches.put(match.id(), match); }
}
