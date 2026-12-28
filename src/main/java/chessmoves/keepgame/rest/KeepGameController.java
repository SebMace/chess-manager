package chessmoves.keepgame.rest;

import chessmoves.domain.GameResult;
import chessmoves.domain.Move;
import chessmoves.domain.Players;
import chessmoves.keepgame.KeepGame;
import chessmoves.keepgame.KeptGame;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class KeepGameController {
    private final KeepGame keepGame;

    public KeepGameController(KeepGame keepGame) {
        this.keepGame = keepGame;
    }

    @PostMapping("/games")
    @ResponseStatus(HttpStatus.CREATED)
    public KeptGameResponse keep(@RequestBody GameToKeepRequest request) {
        List<Move> moves = request.moves().stream().map(Move::new).toList();
        Players players = new Players(request.white(), request.black());
        KeptGame kept = keepGame.keep(moves, players, request.result());
        return new KeptGameResponse(kept.id().value(), kept.pgn());
    }

    public record GameToKeepRequest(List<String> moves, String white, String black, GameResult result) {
    }

    public record KeptGameResponse(UUID id, String pgn) {
    }
}
