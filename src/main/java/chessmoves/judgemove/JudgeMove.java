package chessmoves.judgemove;

import chessmoves.domain.OwnerId;
import chessmoves.domain.ChessRules;
import chessmoves.domain.Game;
import chessmoves.domain.GameId;
import chessmoves.domain.MoveJudgement;
import chessmoves.domain.VariationStep;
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

    public Optional<Map<Integer, MoveJudgement>> judgementsOf(OwnerId owner, GameId id) {
        return keptGames.pgnOf(owner, id).map(pgnReader::judgementsOf);
    }

    /** Writes the judgement in the kept game and answers with the PGN kept, or nothing if no such game is kept. */
    public Optional<String> judge(OwnerId owner, GameId id, int move, MoveJudgement judgement) {
        return annotate(owner, id, game -> game.judge(move, judgement));
    }

    public Optional<String> withdraw(OwnerId owner, GameId id, int move) {
        return annotate(owner, id, game -> game.withdrawJudgement(move));
    }

    /** Judges a move of a variation of the kept game, which answers as for a move of the game. */
    public Optional<String> judgeInVariation(OwnerId owner, GameId id, VariationStep move, MoveJudgement judgement) {
        return annotate(owner, id, game -> game.judgeInVariation(move, judgement));
    }

    public Optional<String> withdrawInVariation(OwnerId owner, GameId id, VariationStep move) {
        return annotate(owner, id, game -> game.withdrawJudgementInVariation(move));
    }

    private Optional<String> annotate(OwnerId owner, GameId id, Consumer<Game> annotation) {
        return AnnotatedGame.annotate(owner, id, annotation, keptGames, pgnReader, rules);
    }
}
