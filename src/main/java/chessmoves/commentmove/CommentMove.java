package chessmoves.commentmove;

import chessmoves.domain.OwnerId;
import chessmoves.domain.ChessRules;
import chessmoves.domain.Game;
import chessmoves.domain.GameId;
import chessmoves.domain.VariationStep;
import chessmoves.ports.AnnotatedGame;
import chessmoves.ports.KeptGames;
import chessmoves.ports.PgnReader;

import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/** A player says something about a move of a kept game. A move is named by its half-move, the first being 1. */
public class CommentMove {
    private final PgnReader pgnReader;
    private final ChessRules rules;
    private final KeptGames keptGames;

    public CommentMove(PgnReader pgnReader, ChessRules rules, KeptGames keptGames) {
        this.pgnReader = pgnReader;
        this.rules = rules;
        this.keptGames = keptGames;
    }

    public Optional<Map<Integer, String>> commentsOf(OwnerId owner, GameId id) {
        return keptGames.pgnOf(owner, id).map(pgnReader::commentsOf);
    }

    /** Writes the comment in the kept game and answers with the PGN kept, or nothing if no such game is kept. */
    public Optional<String> comment(OwnerId owner, GameId id, int move, String comment) {
        return annotate(owner, id, game -> game.comment(move, comment));
    }

    public Optional<String> withdraw(OwnerId owner, GameId id, int move) {
        return comment(owner, id, move, "");
    }

    /** Comments a move of a variation of the kept game, which answers as for a move of the game. */
    public Optional<String> commentInVariation(OwnerId owner, GameId id, VariationStep move, String comment) {
        return annotate(owner, id, game -> game.commentInVariation(move, comment));
    }

    public Optional<String> withdrawInVariation(OwnerId owner, GameId id, VariationStep move) {
        return commentInVariation(owner, id, move, "");
    }

    private Optional<String> annotate(OwnerId owner, GameId id, Consumer<Game> annotation) {
        return AnnotatedGame.annotate(owner, id, annotation, keptGames, pgnReader, rules);
    }
}
