package chessmoves.commentmove.rest;

import chessmoves.commentmove.CommentMove;
import chessmoves.domain.GameId;
import chessmoves.domain.GameStillInProgress;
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
    public ResponseEntity<List<CommentedMoveResponse>> commentsOf(@PathVariable UUID id) {
        return ResponseEntity.of(commentMove.commentsOf(new GameId(id)).map(CommentMoveController::response));
    }

    @PutMapping("/games/{id}/moves/{move}/comment")
    public ResponseEntity<KeptCommentResponse> comment(@PathVariable UUID id, @PathVariable int move,
            @RequestBody CommentRequest request) {
        return ResponseEntity.of(commentMove.comment(new GameId(id), move, request.comment())
                .map(KeptCommentResponse::new));
    }

    @DeleteMapping("/games/{id}/moves/{move}/comment")
    public ResponseEntity<KeptCommentResponse> withdraw(@PathVariable UUID id, @PathVariable int move) {
        return ResponseEntity.of(commentMove.withdraw(new GameId(id), move).map(KeptCommentResponse::new));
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
