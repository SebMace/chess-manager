package chessmoves.keepgame;

import chessmoves.domain.ChessRules;
import chessmoves.domain.Game;
import chessmoves.domain.GameId;
import chessmoves.domain.GameResult;
import chessmoves.domain.Move;
import chessmoves.domain.Players;
import chessmoves.domain.Position;
import chessmoves.ports.KeptGames;

import java.util.List;

/** A player keeps a game entered from the standard position, once the rules have checked its moves again. */
public class KeepGame {
    private final ChessRules rules;
    private final KeptGames keptGames;

    public KeepGame(ChessRules rules, KeptGames keptGames) {
        this.rules = rules;
        this.keptGames = keptGames;
    }

    public KeptGame keep(List<Move> moves, Players players, GameResult result) {
        Game game = Game.startingFrom(Position.STANDARD);
        moves.forEach(move -> game.play(move, rules));
        GameId id = GameId.random();
        String pgn = game.pgn(players, result);
        keptGames.keep(id, pgn);
        return new KeptGame(id, pgn);
    }
}
