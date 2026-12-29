package chessmoves.ports;

import chessmoves.domain.GameId;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryKeptGames implements KeptGames {
    private final Map<GameId, String> games = new LinkedHashMap<>();

    @Override
    public void keep(GameId id, String pgn) {
        games.put(id, pgn);
    }

    @Override
    public List<StoredGame> all() {
        return games.entrySet().stream().map(game -> new StoredGame(game.getKey(), game.getValue())).toList();
    }

    @Override
    public void delete(GameId id) {
        games.remove(id);
    }

    @Override
    public Optional<String> pgnOf(GameId id) {
        return Optional.ofNullable(games.get(id));
    }

    @Override
    public void rewrite(GameId id, String pgn) {
        games.replace(id, pgn);
    }
}
