package chessmoves.evaluateposition.rest;

import chessmoves.domain.GameId;
import chessmoves.domain.GameStillInProgress;
import chessmoves.domain.OwnerId;
import chessmoves.domain.PositionEvaluation;
import chessmoves.evaluateposition.EvaluatePosition;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
public class EvaluatePositionController {
    private final EvaluatePosition evaluatePosition;

    public EvaluatePositionController(EvaluatePosition evaluatePosition) {
        this.evaluatePosition = evaluatePosition;
    }

    @GetMapping("/games/{id}/evaluations")
    public ResponseEntity<List<EvaluatedPositionResponse>> evaluationsOf(@PathVariable UUID id, Principal player) {
        return ResponseEntity.of(evaluatePosition.evaluationsOf(OwnerId.of(player.getName()), new GameId(id))
                .map(EvaluatePositionController::response));
    }

    @PutMapping("/games/{id}/moves/{move}/evaluation")
    public ResponseEntity<KeptEvaluationResponse> evaluate(@PathVariable UUID id, @PathVariable int move,
            @RequestBody EvaluationRequest request, Principal player) {
        return ResponseEntity.of(evaluatePosition.evaluate(OwnerId.of(player.getName()), new GameId(id), move,
                request.evaluation()).map(KeptEvaluationResponse::new));
    }

    @DeleteMapping("/games/{id}/moves/{move}/evaluation")
    public ResponseEntity<KeptEvaluationResponse> withdraw(@PathVariable UUID id, @PathVariable int move, Principal player) {
        return ResponseEntity.of(evaluatePosition.withdraw(OwnerId.of(player.getName()), new GameId(id), move)
                .map(KeptEvaluationResponse::new));
    }

    @ExceptionHandler(GameStillInProgress.class)
    public ResponseEntity<RefusalResponse> refuseAGameStillInProgress() {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new RefusalResponse("game-in-progress"));
    }

    private static List<EvaluatedPositionResponse> response(Map<Integer, PositionEvaluation> evaluations) {
        return evaluations.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(evaluated -> new EvaluatedPositionResponse(evaluated.getKey(), evaluated.getValue()))
                .toList();
    }

    public record EvaluationRequest(PositionEvaluation evaluation) {
    }

    public record EvaluatedPositionResponse(int move, PositionEvaluation evaluation) {
    }

    public record KeptEvaluationResponse(String pgn) {
    }

    public record RefusalResponse(String refusal) {
    }
}
