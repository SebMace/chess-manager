package chessmoves.keptgames.rest;

import chessmoves.domain.OwnerId;
import java.security.Principal;
import chessmoves.domain.GameResult;
import chessmoves.keptgames.ConsultKeptGames;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class ConsultKeptGamesController {
    private final ConsultKeptGames consultKeptGames;

    public ConsultKeptGamesController(ConsultKeptGames consultKeptGames) {
        this.consultKeptGames = consultKeptGames;
    }

    @GetMapping("/games")
    public List<ListedGameResponse> keptGames(Principal player) {
        return consultKeptGames.keptGames(OwnerId.of(player.getName())).stream()
                .map(game -> new ListedGameResponse(game.id().value(), game.players().white(),
                        game.players().black(), game.result(), game.pgn()))
                .toList();
    }

    public record ListedGameResponse(UUID id, String white, String black, GameResult result, String pgn) {
    }
}
