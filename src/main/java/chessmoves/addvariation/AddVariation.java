package chessmoves.addvariation;

import chessmoves.domain.ChessRules;
import chessmoves.domain.Game;
import chessmoves.domain.GameId;
import chessmoves.domain.GameResult;
import chessmoves.domain.Move;
import chessmoves.domain.Pgn;
import chessmoves.ports.KeptGames;
import chessmoves.ports.PgnReader;
import chessmoves.ports.RecordedGame;

import java.util.List;
import java.util.Optional;

/** A player proposes, on a kept game, another line instead of a move that was played. */
public class AddVariation {
    private final PgnReader pgnReader;
    private final ChessRules rules;
    private final KeptGames keptGames;

    public AddVariation(PgnReader pgnReader, ChessRules rules, KeptGames keptGames) {
        this.pgnReader = pgnReader;
        this.rules = rules;
        this.keptGames = keptGames;
    }

    /** The lines proposed on a kept game, each move with the position it leads to. */
    public Optional<ProposedVariations> variationsOf(GameId id) {
        return keptGames.pgnOf(id)
                .map(pgn -> new ProposedVariations(pgn, gameWithItsVariations(pgn, pgnReader.read(pgn)).variations()));
    }

    /** Writes the line in the kept game and answers with the PGN kept, or nothing if no such game is kept. */
    public Optional<String> propose(GameId id, int insteadOfMove, List<Move> line) {
        return keptGames.pgnOf(id).map(pgn -> {
            RecordedGame recorded = pgnReader.read(pgn);
            if (recorded.result() == GameResult.UNKNOWN) {
                throw new GameStillInProgress();
            }
            Game game = gameWithItsVariations(pgn, recorded);
            game.propose(line, insteadOfMove, rules);
            String rewritten = game.pgn(Pgn.playersOf(pgn), recorded.result());
            keptGames.rewrite(id, rewritten);
            return rewritten;
        });
    }

    private Game gameWithItsVariations(String pgn, RecordedGame recorded) {
        Game game = Game.startingFrom(recorded.startingPosition());
        recorded.moves().forEach(move -> game.play(move, rules));
        pgnReader.variationsOf(pgn)
                .forEach(proposed -> game.propose(proposed.moves(), proposed.insteadOfMove(), rules));
        return game;
    }
}
