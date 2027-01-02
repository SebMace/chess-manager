package chessmoves.keepgame.rest;

import chessmoves.domain.OwnerId;
import java.security.Principal;
import chessmoves.domain.GameId;
import chessmoves.domain.GameResult;
import chessmoves.domain.ImpossibleRating;
import chessmoves.domain.Move;
import chessmoves.domain.Players;
import chessmoves.keepgame.GameAlreadyOver;
import chessmoves.keepgame.KeepGame;
import chessmoves.keepgame.KeptGame;
import chessmoves.keepgame.PlayersAlreadySet;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.OptionalInt;
import java.util.UUID;

@RestController
public class KeepGameController {
    private final KeepGame keepGame;

    public KeepGameController(KeepGame keepGame) {
        this.keepGame = keepGame;
    }

    @PostMapping("/games")
    @ResponseStatus(HttpStatus.CREATED)
    public KeptGameResponse keep(@RequestBody GameToKeepRequest request, Principal player) {
        List<Move> moves = request.moves().stream().map(Move::new).toList();
        Players players = request.players();
        KeptGame kept = keepGame.keep(OwnerId.of(player.getName()), moves, players, request.result());
        return new KeptGameResponse(kept.id().value(), kept.pgn());
    }

    @PutMapping("/games/{id}")
    public ResponseEntity<KeptGameResponse> keepAgain(@PathVariable UUID id, @RequestBody GameToKeepRequest request, Principal player) {
        List<Move> moves = request.moves().stream().map(Move::new).toList();
        Players players = request.players();
        return ResponseEntity.of(keepGame.keepAgain(OwnerId.of(player.getName()), new GameId(id), moves, players, request.result())
                .map(kept -> new KeptGameResponse(kept.id().value(), kept.pgn())));
    }

    @ExceptionHandler(GameAlreadyOver.class)
    public ResponseEntity<RefusalResponse> refuseAGameAlreadyOver() {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new RefusalResponse("game-over"));
    }

    @ExceptionHandler(PlayersAlreadySet.class)
    public ResponseEntity<RefusalResponse> refuseToChangeThePlayers() {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new RefusalResponse("players-set"));
    }

    @ExceptionHandler(ImpossibleRating.class)
    public ResponseEntity<RefusalResponse> refuseAnImpossibleRating() {
        return ResponseEntity.badRequest().body(new RefusalResponse("impossible-rating"));
    }

    /** The ratings are left out when they are not told. */
    public record GameToKeepRequest(List<String> moves, String white, String black, GameResult result,
            Integer whiteElo, Integer blackElo) {
        Players players() {
            return new Players(white, black, ratingOf(whiteElo), ratingOf(blackElo));
        }

        private static OptionalInt ratingOf(Integer rating) {
            return rating == null ? OptionalInt.empty() : OptionalInt.of(rating);
        }
    }

    public record KeptGameResponse(UUID id, String pgn) {
    }

    public record RefusalResponse(String refusal) {
    }
}
