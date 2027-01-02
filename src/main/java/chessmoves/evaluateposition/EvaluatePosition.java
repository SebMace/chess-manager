package chessmoves.evaluateposition;

import chessmoves.domain.ChessRules;
import chessmoves.domain.Game;
import chessmoves.domain.GameId;
import chessmoves.domain.OwnerId;
import chessmoves.domain.PositionEvaluation;
import chessmoves.ports.AnnotatedGame;
import chessmoves.ports.KeptGames;
import chessmoves.ports.PgnReader;

import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * A player says who stands better in a position of a kept game. A position is named by the half-move that led to it,
 * the first being 1.
 */
public class EvaluatePosition {
    private final PgnReader pgnReader;
    private final ChessRules rules;
    private final KeptGames keptGames;

    public EvaluatePosition(PgnReader pgnReader, ChessRules rules, KeptGames keptGames) {
        this.pgnReader = pgnReader;
        this.rules = rules;
        this.keptGames = keptGames;
    }

    public Optional<Map<Integer, PositionEvaluation>> evaluationsOf(OwnerId owner, GameId id) {
        return keptGames.pgnOf(owner, id).map(pgnReader::evaluationsOf);
    }

    /** Writes the evaluation in the kept game and answers with the PGN kept, or nothing if no such game is kept. */
    public Optional<String> evaluate(OwnerId owner, GameId id, int move, PositionEvaluation evaluation) {
        return annotate(owner, id, game -> game.evaluate(move, evaluation));
    }

    public Optional<String> withdraw(OwnerId owner, GameId id, int move) {
        return annotate(owner, id, game -> game.withdrawEvaluation(move));
    }

    private Optional<String> annotate(OwnerId owner, GameId id, Consumer<Game> annotation) {
        return AnnotatedGame.annotate(owner, id, annotation, keptGames, pgnReader, rules);
    }
}
