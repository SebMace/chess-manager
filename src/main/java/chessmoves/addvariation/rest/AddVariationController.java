package chessmoves.addvariation.rest;

import chessmoves.domain.OwnerId;
import java.security.Principal;
import chessmoves.addvariation.AddVariation;
import chessmoves.addvariation.ProposedVariations;
import chessmoves.domain.Annotations;
import chessmoves.domain.GameId;
import chessmoves.domain.GameStillInProgress;
import chessmoves.domain.Move;
import chessmoves.domain.MoveJudgement;
import chessmoves.domain.PlayedMove;
import chessmoves.domain.SameAsPlayedMove;
import chessmoves.domain.Variation;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

@RestController
public class AddVariationController {
    private final AddVariation addVariation;

    public AddVariationController(AddVariation addVariation) {
        this.addVariation = addVariation;
    }

    @GetMapping("/games/{id}/variations")
    public ResponseEntity<ProposedVariationsResponse> variationsOf(@PathVariable UUID id, Principal player) {
        return ResponseEntity.of(addVariation.variationsOf(OwnerId.of(player.getName()), new GameId(id)).map(AddVariationController::response));
    }

    /** The line replaces the one proposed before instead of that move; a line without a move withdraws it. */
    @PutMapping("/games/{id}/variations/{insteadOf}")
    public ResponseEntity<KeptLineResponse> propose(@PathVariable UUID id, @PathVariable int insteadOf,
            @RequestBody LineRequest request, Principal player) {
        List<Move> line = request.moves().stream().map(Move::new).toList();
        return ResponseEntity.of(addVariation.propose(OwnerId.of(player.getName()), new GameId(id), insteadOf, line).map(KeptLineResponse::new));
    }

    @ExceptionHandler(SameAsPlayedMove.class)
    public ResponseEntity<RefusalResponse> refuseTheMovePlayed() {
        return ResponseEntity.badRequest().body(new RefusalResponse("same-as-played"));
    }

    @ExceptionHandler(GameStillInProgress.class)
    public ResponseEntity<RefusalResponse> refuseAGameStillInProgress() {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new RefusalResponse("game-in-progress"));
    }

    private static ProposedVariationsResponse response(ProposedVariations proposed) {
        return new ProposedVariationsResponse(proposed.pgn(), proposed.variations().stream()
                .map(variation -> new VariationResponse(variation.insteadOfMove(), movesOf(variation)))
                .toList());
    }

    private static List<MoveResponse> movesOf(Variation variation) {
        Annotations told = variation.annotations();
        return IntStream.rangeClosed(1, variation.moves().size())
                .mapToObj(step -> {
                    PlayedMove played = variation.moves().get(step - 1);
                    return new MoveResponse(played.move().san(), played.position().fen(),
                            told.judgements().get(step), told.comments().get(step));
                })
                .toList();
    }

    public record LineRequest(List<String> moves) {
    }

    public record ProposedVariationsResponse(String pgn, List<VariationResponse> variations) {
    }

    public record VariationResponse(int insteadOf, List<MoveResponse> moves) {
    }

    /** A move without a judgement or a comment leaves them out. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record MoveResponse(String san, String position, MoveJudgement judgement, String comment) {
    }

    public record KeptLineResponse(String pgn) {
    }

    public record RefusalResponse(String refusal) {
    }
}
