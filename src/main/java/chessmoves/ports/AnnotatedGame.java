package chessmoves.ports;

import chessmoves.domain.OwnerId;
import chessmoves.domain.ChessRules;
import chessmoves.domain.Game;
import chessmoves.domain.GameId;
import chessmoves.domain.GameResult;
import chessmoves.domain.GameStillInProgress;
import chessmoves.domain.Pgn;
import chessmoves.domain.VariationStep;

import java.util.Optional;
import java.util.function.Consumer;

/** Rebuilds the game of a PGN written by this application, with everything it was annotated with. */
public final class AnnotatedGame {
    private AnnotatedGame() {
    }

    /**
     * Annotates a finished kept game, writes it over and answers with the PGN kept, or nothing if no such game is
     * kept.
     */
    public static Optional<String> annotate(OwnerId owner, GameId id, Consumer<Game> annotation, KeptGames keptGames,
            PgnReader reader, ChessRules rules) {
        return keptGames.pgnOf(owner, id).map(pgn -> {
            GameResult result = Pgn.resultOf(pgn);
            if (result == GameResult.UNKNOWN) {
                throw new GameStillInProgress();
            }
            Game game = readFrom(pgn, reader, rules);
            annotation.accept(game);
            String rewritten = game.pgn(Pgn.playersOf(pgn), result);
            keptGames.rewrite(owner, id, rewritten);
            return rewritten;
        });
    }

    public static Game readFrom(String pgn, PgnReader reader, ChessRules rules) {
        RecordedGame recorded = reader.read(pgn);
        Game game = Game.startingFrom(recorded.startingPosition());
        recorded.moves().forEach(move -> game.play(move, rules));
        reader.variationsOf(pgn).forEach(proposed -> proposeTo(game, proposed, rules));
        reader.judgementsOf(pgn).forEach(game::judge);
        reader.evaluationsOf(pgn).forEach(game::evaluate);
        reader.commentsOf(pgn).forEach(game::comment);
        return game;
    }

    private static void proposeTo(Game game, RecordedVariation proposed, ChessRules rules) {
        int insteadOf = proposed.insteadOfMove();
        game.propose(proposed.moves(), insteadOf, rules);
        proposed.annotations().judgements().forEach((step, judgement) ->
                game.judgeInVariation(new VariationStep(insteadOf, step), judgement));
        proposed.annotations().comments().forEach((step, comment) ->
                game.commentInVariation(new VariationStep(insteadOf, step), comment));
    }
}
