package chessmoves.ports;

import chessmoves.domain.OwnerId;
import chessmoves.domain.GameId;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryKeptGames implements KeptGames {
    private final Map<GameId, Kept> games = new LinkedHashMap<>();

    @Override
    public void keep(OwnerId owner, GameId id, String pgn) {
        games.put(id, new Kept(owner, pgn));
    }

    @Override
    public List<StoredGame> keptBy(OwnerId owner) {
        return games.entrySet().stream()
                .filter(game -> game.getValue().owner().equals(owner))
                .map(game -> new StoredGame(game.getKey(), game.getValue().pgn()))
                .toList();
    }

    @Override
    public void delete(OwnerId owner, GameId id) {
        if (pgnOf(owner, id).isPresent()) {
            games.remove(id);
        }
    }

    @Override
    public Optional<String> pgnOf(OwnerId owner, GameId id) {
        return Optional.ofNullable(games.get(id))
                .filter(game -> game.owner().equals(owner))
                .map(Kept::pgn);
    }

    @Override
    public void rewrite(OwnerId owner, GameId id, String pgn) {
        if (pgnOf(owner, id).isPresent()) {
            games.put(id, new Kept(owner, pgn));
        }
    }

    private record Kept(OwnerId owner, String pgn) {
    }
}
