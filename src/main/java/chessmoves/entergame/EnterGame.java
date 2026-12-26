package chessmoves.entergame;

import chessmoves.domain.BoardMove;
import chessmoves.domain.ChessRules;
import chessmoves.domain.Game;
import chessmoves.domain.Move;
import chessmoves.domain.Position;

import java.util.List;

/** A player enters a game from the standard position, one move made on the board at a time. */
public class EnterGame {
    private final ChessRules rules;

    public EnterGame(ChessRules rules) {
        this.rules = rules;
    }

    public Game playOnBoard(List<Move> movesSoFar, BoardMove next) {
        Game game = gameAfter(movesSoFar);
        game.playOnBoard(next, rules);
        return game;
    }

    public Game playOnlyMoveTo(List<Move> movesSoFar, String square, BoardMove.Promotion promotion) {
        Game game = gameAfter(movesSoFar);
        game.playOnlyMoveTo(square, promotion, rules);
        return game;
    }

    private Game gameAfter(List<Move> movesSoFar) {
        Game game = Game.startingFrom(Position.STANDARD);
        movesSoFar.forEach(move -> game.play(move, rules));
        return game;
    }
}
