package chessmoves.judgemove;

import chessmoves.domain.ChessRules;
import chessmoves.domain.Game;
import chessmoves.domain.GameId;
import chessmoves.domain.GameResult;
import chessmoves.domain.GameStillInProgress;
import chessmoves.domain.MoveJudgement;
import chessmoves.domain.Pgn;
import chessmoves.ports.AnnotatedGame;
import chessmoves.ports.KeptGames;
import chessmoves.ports.PgnReader;

import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/** A player says how good a move of a kept game was. A move is named by its half-move, the first being 1. */
public class JudgeMove {
    private final PgnReader pgnReader;
    private final ChessRules rules;
    private final KeptGames keptGames;

    public JudgeMove(PgnReader pgnReader, ChessRules rules, KeptGames keptGames) {
        this.pgnReader = pgnReader;
        this.rules = rules;
        this.keptGames = keptGames;
    }

    public Optional<Map<Integer, MoveJudgement>> judgementsOf(GameId id) {
        return keptGames.pgnOf(id).map(pgnReader::judgementsOf);
    }

    /** Writes the judgement in the kept game and answers with the PGN kept, or nothing if no such game is kept. */
    public Optional<String> judge(GameId id, int move, MoveJudgement judgement) {
        return annotate(id, game -> game.judge(move, judgement));
    }

    public Optional<String> withdraw(GameId id, int move) {
        return annotate(id, game -> game.withdrawJudgement(move));
    }

    private Optional<String> annotate(GameId id, Consumer<Game> annotation) {
        return keptGames.pgnOf(id).map(pgn -> {
            GameResult result = Pgn.resultOf(pgn);
            if (result == GameResult.UNKNOWN) {
                throw new GameStillInProgress();
            }
            Game game = AnnotatedGame.readFrom(pgn, pgnReader, rules);
            annotation.accept(game);
            String rewritten = game.pgn(Pgn.playersOf(pgn), result);
            keptGames.rewrite(id, rewritten);
            return rewritten;
        });
    }
}
