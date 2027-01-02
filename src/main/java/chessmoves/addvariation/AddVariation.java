package chessmoves.addvariation;

import chessmoves.domain.OwnerId;
import chessmoves.domain.ChessRules;
import chessmoves.domain.Game;
import chessmoves.domain.GameId;
import chessmoves.domain.GameResult;
import chessmoves.domain.GameStillInProgress;
import chessmoves.domain.Move;
import chessmoves.domain.Pgn;
import chessmoves.ports.AnnotatedGame;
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
    public Optional<ProposedVariations> variationsOf(OwnerId owner, GameId id) {
        return keptGames.pgnOf(owner, id)
                .map(pgn -> new ProposedVariations(pgn, AnnotatedGame.readFrom(pgn, pgnReader, rules).variations()));
    }

    /** Writes the line in the kept game and answers with the PGN kept, or nothing if no such game is kept. */
    public Optional<String> propose(OwnerId owner, GameId id, int insteadOfMove, List<Move> line) {
        return keptGames.pgnOf(owner, id).map(pgn -> {
            RecordedGame recorded = pgnReader.read(pgn);
            if (recorded.result() == GameResult.UNKNOWN) {
                throw new GameStillInProgress();
            }
            Game game = AnnotatedGame.readFrom(pgn, pgnReader, rules);
            game.propose(line, insteadOfMove, rules);
            String rewritten = game.pgn(Pgn.playersOf(pgn), recorded.result());
            keptGames.rewrite(owner, id, rewritten);
            return rewritten;
        });
    }
}
