package chessmoves.deletegame;

import chessmoves.domain.GameId;
import chessmoves.ports.InMemoryKeptGames;
import chessmoves.ports.StoredGame;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DeleteGameTests {
    private final InMemoryKeptGames keptGames = new InMemoryKeptGames();
    private final DeleteGame deleteGame = new DeleteGame(keptGames);

    @Test
    void deletes_the_chosen_game_only() {
        GameId chosen = GameId.random();
        GameId other = GameId.random();
        keptGames.keep(chosen, "chosen");
        keptGames.keep(other, "other");

        deleteGame.delete(chosen);

        assertEquals(List.of(new StoredGame(other, "other")), keptGames.all());
    }
}
