package chessmoves.replaygame.rest;

import chessmoves.domain.Game;
import chessmoves.domain.IllegalMove;
import chessmoves.ports.UnreadablePgn;
import chessmoves.replaygame.ReplayGame;
import chessmoves.replaygame.ReplayedGame;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class ReplayGameController {
    private final ReplayGame replayGame;

    public ReplayGameController(ReplayGame replayGame) {
        this.replayGame = replayGame;
    }

    /** A POST because a PGN is too long for an address; nothing is stored. */
    @PostMapping("/games/replay")
    public ReplayResponse replay(@RequestBody ReplayRequest request) {
        ReplayedGame replayed = replayGame.replay(request.pgn());
        Game game = replayed.game();
        List<MoveResponse> moves = game.playedMoves().stream()
                .map(played -> new MoveResponse(played.move().san(), played.position().fen()))
                .toList();
        return new ReplayResponse(game.startingPosition().fen(), moves, replayed.result().name());
    }

    @ExceptionHandler(IllegalMove.class)
    public ResponseEntity<IllegalMoveResponse> refuseIllegalMove(IllegalMove refusal) {
        return ResponseEntity.badRequest().body(new IllegalMoveResponse(refusal.numberedMove()));
    }

    @ExceptionHandler(UnreadablePgn.class)
    public ResponseEntity<Void> refuseUnreadablePgn() {
        return ResponseEntity.badRequest().build();
    }

    public record ReplayRequest(String pgn) {
    }

    public record ReplayResponse(String startingPosition, List<MoveResponse> moves, String result) {
    }

    public record MoveResponse(String san, String position) {
    }

    public record IllegalMoveResponse(String illegalMove) {
    }
}
