package chessmoves.deletegame;

import chessmoves.domain.OwnerId;
import chessmoves.domain.GameId;
import chessmoves.ports.KeptGames;

/** A player deletes a kept game. Deleting a game already deleted changes nothing. */
public class DeleteGame {
    private final KeptGames keptGames;

    public DeleteGame(KeptGames keptGames) {
        this.keptGames = keptGames;
    }

    public void delete(OwnerId owner, GameId id) {
        keptGames.delete(owner, id);
    }
}
