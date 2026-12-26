package chessmoves.entergame.rest;

import chessmoves.domain.BoardMove;
import chessmoves.domain.Game;
import chessmoves.domain.IllegalBoardMove;
import chessmoves.domain.Move;
import chessmoves.domain.NoPieceReaches;
import chessmoves.domain.PromotionChoiceMissing;
import chessmoves.domain.SeveralPiecesReach;
import chessmoves.entergame.EnterGame;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class EnterGameController {
    private final EnterGame enterGame;

    public EnterGameController(EnterGame enterGame) {
        this.enterGame = enterGame;
    }

    /** Nothing is stored: the player sends the moves entered so far with the next one. */
    @PostMapping("/games/moves")
    public EnteredGameResponse play(@RequestBody BoardMoveRequest request) {
        return written(enterGame.playOnBoard(movesOf(request.moves()),
                new BoardMove(request.from(), request.to(), request.promotion())));
    }

    @PostMapping("/games/moves/to")
    public EnteredGameResponse playTo(@RequestBody ChosenSquareRequest request) {
        return written(enterGame.playOnlyMoveTo(movesOf(request.moves()), request.to(), request.promotion()));
    }

    private static List<Move> movesOf(List<String> sans) {
        return sans.stream().map(Move::new).toList();
    }

    private static EnteredGameResponse written(Game game) {
        List<MoveResponse> moves = game.playedMoves().stream()
                .map(played -> new MoveResponse(played.move().san(), played.position().fen()))
                .toList();
        return new EnteredGameResponse(game.startingPosition().fen(), moves);
    }

    @ExceptionHandler(IllegalBoardMove.class)
    public ResponseEntity<RefusalResponse> refuseIllegalMove() {
        return ResponseEntity.badRequest().body(new RefusalResponse("illegal-move"));
    }

    @ExceptionHandler(PromotionChoiceMissing.class)
    public ResponseEntity<RefusalResponse> askForThePromotion() {
        return ResponseEntity.badRequest().body(new RefusalResponse("promotion-required"));
    }

    @ExceptionHandler(SeveralPiecesReach.class)
    public ResponseEntity<RefusalResponse> leaveTheChoiceOfThePiece() {
        return ResponseEntity.badRequest().body(new RefusalResponse("several-pieces"));
    }

    @ExceptionHandler(NoPieceReaches.class)
    public ResponseEntity<RefusalResponse> refuseUnreachableSquare() {
        return ResponseEntity.badRequest().body(new RefusalResponse("no-piece"));
    }

    public record ChosenSquareRequest(List<String> moves, String to, BoardMove.Promotion promotion) {
    }

    public record BoardMoveRequest(List<String> moves, String from, String to, BoardMove.Promotion promotion) {
    }

    public record EnteredGameResponse(String startingPosition, List<MoveResponse> moves) {
    }

    public record MoveResponse(String san, String position) {
    }

    public record RefusalResponse(String refusal) {
    }
}
