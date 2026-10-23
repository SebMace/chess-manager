package competition.persistence;

import competition.domain.Match;
import competition.domain.MatchId;
import competition.ports.MatchRepository;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.Optional;

public class JdbcMatchRepository implements MatchRepository {
    private final JdbcClient jdbc;

    public JdbcMatchRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Match> find(MatchId matchId) {
        return Optional.empty();
    }

    @Override
    public void save(Match match) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
