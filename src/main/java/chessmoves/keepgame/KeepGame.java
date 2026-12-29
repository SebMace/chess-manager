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
import java.util.Optional;

/** A player keeps a game entered from the standard position, once the rules have checked its moves again. */
public class KeepGame {
    private final ChessRules rules;
    private final KeptGames keptGames;

    public KeepGame(ChessRules rules, KeptGames keptGames) {
        this.rules = rules;
        this.keptGames = keptGames;
    }

    public KeptGame keep(List<Move> moves, Players players, GameResult result) {
        Game game = gameAfter(moves);
        GameId id = GameId.random();
        String pgn = game.pgn(players, result);
        keptGames.keep(id, pgn);
        return new KeptGame(id, pgn);
    }

    /** Writes over a game already kept, which keeps its identity; nothing if no such game is kept. */
    public Optional<KeptGame> keepAgain(GameId id, List<Move> moves, Players players, GameResult result) {
        return keptGames.pgnOf(id).map(previous -> {
            Game game = gameAfter(moves);
            String pgn = game.pgn(players, result);
            keptGames.rewrite(id, pgn);
            return new KeptGame(id, pgn);
        });
    }

    private Game gameAfter(List<Move> moves) {
        Game game = Game.startingFrom(Position.STANDARD);
        moves.forEach(move -> game.play(move, rules));
        return game;
    }
}
