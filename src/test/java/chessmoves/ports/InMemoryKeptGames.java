package chessmoves.ports;

import chessmoves.domain.OwnerId;
import chessmoves.domain.GameId;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryKeptGames implements KeptGames {
    private final Map<GameId, String> games = new LinkedHashMap<>();

    @Override
    public void keep(OwnerId owner, GameId id, String pgn) {
        games.put(id, pgn);
    }

    @Override
    public List<StoredGame> keptBy(OwnerId owner) {
        return games.entrySet().stream().map(game -> new StoredGame(game.getKey(), game.getValue())).toList();
    }

    @Override
    public void delete(OwnerId owner, GameId id) {
        games.remove(id);
    }

    @Override
    public Optional<String> pgnOf(OwnerId owner, GameId id) {
        return Optional.ofNullable(games.get(id));
    }

    @Override
    public void rewrite(OwnerId owner, GameId id, String pgn) {
        games.replace(id, pgn);
    }
}
