package chessmoves.deletegame.rest;

import chessmoves.domain.OwnerId;
import java.security.Principal;
import chessmoves.deletegame.DeleteGame;
import chessmoves.domain.GameId;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
public class DeleteGameController {
    private final DeleteGame deleteGame;

    public DeleteGameController(DeleteGame deleteGame) {
        this.deleteGame = deleteGame;
    }

    @DeleteMapping("/games/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id, Principal player) {
        deleteGame.delete(OwnerId.of(player.getName()), new GameId(id));
    }
}
