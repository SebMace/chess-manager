package chessmoves.commentmove.rest;

import chessmoves.domain.OwnerId;
import java.security.Principal;
import chessmoves.commentmove.CommentMove;
import chessmoves.domain.GameId;
import chessmoves.domain.GameStillInProgress;
import chessmoves.domain.VariationStep;
import chessmoves.domain.UnwritableComment;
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
public class CommentMoveController {
    private final CommentMove commentMove;

    public CommentMoveController(CommentMove commentMove) {
        this.commentMove = commentMove;
    }

    @GetMapping("/games/{id}/comments")
    public ResponseEntity<List<CommentedMoveResponse>> commentsOf(@PathVariable UUID id, Principal player) {
        return ResponseEntity.of(commentMove.commentsOf(OwnerId.of(player.getName()), new GameId(id)).map(CommentMoveController::response));
    }

    @PutMapping("/games/{id}/moves/{move}/comment")
    public ResponseEntity<KeptCommentResponse> comment(@PathVariable UUID id, @PathVariable int move,
            @RequestBody CommentRequest request, Principal player) {
        return ResponseEntity.of(commentMove.comment(OwnerId.of(player.getName()), new GameId(id), move, request.comment())
                .map(KeptCommentResponse::new));
    }

    @DeleteMapping("/games/{id}/moves/{move}/comment")
    public ResponseEntity<KeptCommentResponse> withdraw(@PathVariable UUID id, @PathVariable int move, Principal player) {
        return ResponseEntity.of(commentMove.withdraw(OwnerId.of(player.getName()), new GameId(id), move).map(KeptCommentResponse::new));
    }

    @PutMapping("/games/{id}/variations/{insteadOf}/moves/{step}/comment")
    public ResponseEntity<KeptCommentResponse> commentInVariation(@PathVariable UUID id, @PathVariable int insteadOf,
            @PathVariable int step, @RequestBody CommentRequest request, Principal player) {
        return ResponseEntity.of(commentMove.commentInVariation(OwnerId.of(player.getName()), new GameId(id),
                new VariationStep(insteadOf, step), request.comment()).map(KeptCommentResponse::new));
    }

    @DeleteMapping("/games/{id}/variations/{insteadOf}/moves/{step}/comment")
    public ResponseEntity<KeptCommentResponse> withdrawInVariation(@PathVariable UUID id, @PathVariable int insteadOf,
            @PathVariable int step, Principal player) {
        return ResponseEntity.of(commentMove.withdrawInVariation(OwnerId.of(player.getName()), new GameId(id),
                new VariationStep(insteadOf, step)).map(KeptCommentResponse::new));
    }

    @ExceptionHandler(GameStillInProgress.class)
    public ResponseEntity<RefusalResponse> refuseAGameStillInProgress() {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new RefusalResponse("game-in-progress"));
    }

    @ExceptionHandler(UnwritableComment.class)
    public ResponseEntity<RefusalResponse> refuseAnUnwritableComment() {
        return ResponseEntity.badRequest().body(new RefusalResponse("unwritable-comment"));
    }

    private static List<CommentedMoveResponse> response(Map<Integer, String> comments) {
        return comments.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(commented -> new CommentedMoveResponse(commented.getKey(), commented.getValue()))
                .toList();
    }

    public record CommentRequest(String comment) {
    }

    public record CommentedMoveResponse(int move, String comment) {
    }

    public record KeptCommentResponse(String pgn) {
    }

    public record RefusalResponse(String refusal) {
    }
}
