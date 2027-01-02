package chessmoves.judgemove.rest;

import chessmoves.domain.OwnerId;
import java.security.Principal;
import chessmoves.domain.GameId;
import chessmoves.domain.GameStillInProgress;
import chessmoves.domain.VariationStep;
import chessmoves.domain.MoveJudgement;
import chessmoves.judgemove.JudgeMove;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
public class JudgeMoveController {
    private final JudgeMove judgeMove;

    public JudgeMoveController(JudgeMove judgeMove) {
        this.judgeMove = judgeMove;
    }

    @GetMapping("/games/{id}/judgements")
    public ResponseEntity<List<JudgedMoveResponse>> judgementsOf(@PathVariable UUID id, Principal player) {
        return ResponseEntity.of(judgeMove.judgementsOf(OwnerId.of(player.getName()), new GameId(id)).map(JudgeMoveController::response));
    }

    @PutMapping("/games/{id}/moves/{move}/judgement")
    public ResponseEntity<KeptJudgementResponse> judge(@PathVariable UUID id, @PathVariable int move,
            @RequestBody JudgementRequest request, Principal player) {
        return ResponseEntity.of(judgeMove.judge(OwnerId.of(player.getName()), new GameId(id), move, request.judgement())
                .map(KeptJudgementResponse::new));
    }

    @DeleteMapping("/games/{id}/moves/{move}/judgement")
    public ResponseEntity<KeptJudgementResponse> withdraw(@PathVariable UUID id, @PathVariable int move, Principal player) {
        return ResponseEntity.of(judgeMove.withdraw(OwnerId.of(player.getName()), new GameId(id), move).map(KeptJudgementResponse::new));
    }

    @PutMapping("/games/{id}/variations/{insteadOf}/moves/{step}/judgement")
    public ResponseEntity<KeptJudgementResponse> judgeInVariation(@PathVariable UUID id, @PathVariable int insteadOf,
            @PathVariable int step, @RequestBody JudgementRequest request, Principal player) {
        return ResponseEntity.of(judgeMove.judgeInVariation(OwnerId.of(player.getName()), new GameId(id),
                new VariationStep(insteadOf, step), request.judgement()).map(KeptJudgementResponse::new));
    }

    @DeleteMapping("/games/{id}/variations/{insteadOf}/moves/{step}/judgement")
    public ResponseEntity<KeptJudgementResponse> withdrawInVariation(@PathVariable UUID id, @PathVariable int insteadOf,
            @PathVariable int step, Principal player) {
        return ResponseEntity.of(judgeMove.withdrawInVariation(OwnerId.of(player.getName()), new GameId(id),
                new VariationStep(insteadOf, step)).map(KeptJudgementResponse::new));
    }

    @ExceptionHandler(GameStillInProgress.class)
    public ResponseEntity<RefusalResponse> refuseAGameStillInProgress() {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new RefusalResponse("game-in-progress"));
    }

    private static List<JudgedMoveResponse> response(Map<Integer, MoveJudgement> judgements) {
        return judgements.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(judged -> new JudgedMoveResponse(judged.getKey(), judged.getValue()))
                .toList();
    }

    public record JudgementRequest(MoveJudgement judgement) {
    }

    public record JudgedMoveResponse(int move, MoveJudgement judgement) {
    }

    public record KeptJudgementResponse(String pgn) {
    }

    public record RefusalResponse(String refusal) {
    }
}
