package chessmoves.keepgame;

import chessmoves.domain.OwnerId;
import chessmoves.domain.ChessRules;
import chessmoves.domain.Game;
import chessmoves.domain.GameId;
import chessmoves.domain.GameResult;
import chessmoves.domain.Move;
import chessmoves.domain.Pgn;
import chessmoves.domain.Players;
import chessmoves.domain.Position;
import chessmoves.ports.KeptGames;
import chessmoves.ports.PgnReader;

import java.util.List;
import java.util.Optional;

/** A player keeps a game entered from the standard position, once the rules have checked its moves again. */
public class KeepGame {
    private final PgnReader pgnReader;
    private final ChessRules rules;
    private final KeptGames keptGames;

    public KeepGame(PgnReader pgnReader, ChessRules rules, KeptGames keptGames) {
        this.pgnReader = pgnReader;
        this.rules = rules;
        this.keptGames = keptGames;
    }

    public KeptGame keep(OwnerId owner, List<Move> moves, Players players, GameResult result) {
        Game game = gameAfter(moves);
        GameId id = GameId.random();
        String pgn = game.pgn(players, result);
        keptGames.keep(owner, id, pgn);
        return new KeptGame(id, pgn);
    }

    /** Writes over a game already kept, which keeps its identity; nothing if no such game is kept. */
    public Optional<KeptGame> keepAgain(OwnerId owner, GameId id, List<Move> moves, Players players, GameResult result) {
        return keptGames.pgnOf(owner, id).map(kept -> {
            if (Pgn.resultOf(kept) != GameResult.UNKNOWN) {
                throw new GameAlreadyOver();
            }
            if (!players.keeps(Pgn.playersOf(kept))) {
                throw new PlayersAlreadySet();
            }
            Game game = gameAfter(moves);
            carryOverVariations(kept, moves, game);
            String pgn = game.pgn(players, result);
            keptGames.rewrite(owner, id, pgn);
            return new KeptGame(id, pgn);
        });
    }

    private Game gameAfter(List<Move> moves) {
        Game game = Game.startingFrom(Position.STANDARD);
        moves.forEach(move -> game.play(move, rules));
        return game;
    }

    /** A variation stays while the move it replaces, and all those before it, are still those of the game. */
    private void carryOverVariations(String kept, List<Move> moves, Game game) {
        List<Move> keptMoves = pgnReader.read(kept).moves();
        pgnReader.variationsOf(kept).stream()
                .filter(variation -> variation.insteadOfMove() <= moves.size()
                        && moves.subList(0, variation.insteadOfMove())
                        .equals(keptMoves.subList(0, variation.insteadOfMove())))
                .forEach(variation -> game.propose(variation.moves(), variation.insteadOfMove(), rules));
    }
}
