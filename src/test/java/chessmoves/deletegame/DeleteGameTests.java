package chessmoves.deletegame;

import java.util.UUID;
import chessmoves.domain.OwnerId;
import chessmoves.domain.GameId;
import chessmoves.ports.InMemoryKeptGames;
import chessmoves.ports.StoredGame;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DeleteGameTests {
    private static final OwnerId PLAYER = new OwnerId(new UUID(0, 7));

    private final InMemoryKeptGames keptGames = new InMemoryKeptGames();
    private final DeleteGame deleteGame = new DeleteGame(keptGames);

    @Test
    void deletes_the_chosen_game_only() {
        GameId chosen = GameId.random();
        GameId other = GameId.random();
        keptGames.keep(PLAYER, chosen, "chosen");
        keptGames.keep(PLAYER, other, "other");

        deleteGame.delete(PLAYER, chosen);

        assertEquals(List.of(new StoredGame(other, "other")), keptGames.keptBy(PLAYER));
    }
}
