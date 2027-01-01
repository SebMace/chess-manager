package chessmoves.commentmove;

import chessmoves.domain.ChessRules;
import chessmoves.domain.Game;
import chessmoves.domain.GameId;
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

    public Optional<Map<Integer, String>> commentsOf(GameId id) {
        return keptGames.pgnOf(id).map(pgnReader::commentsOf);
    }

    /** Writes the comment in the kept game and answers with the PGN kept, or nothing if no such game is kept. */
    public Optional<String> comment(GameId id, int move, String comment) {
        return annotate(id, game -> game.comment(move, comment));
    }

    public Optional<String> withdraw(GameId id, int move) {
        return comment(id, move, "");
    }

    private Optional<String> annotate(GameId id, Consumer<Game> annotation) {
        return AnnotatedGame.annotate(id, annotation, keptGames, pgnReader, rules);
    }
}
