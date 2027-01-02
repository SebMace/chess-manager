package chessmoves.ports;

import chessmoves.domain.MoveJudgement;
import chessmoves.domain.PositionEvaluation;

import java.util.List;
import java.util.Map;

/** Reads the game that a PGN tells. It only reads: whether the moves are legal is for the rules to say. */
public interface PgnReader {
    RecordedGame read(String pgn);

    /** The lines that a PGN written by this application proposes instead of moves of its game. */
    List<RecordedVariation> variationsOf(String pgn);

    /** The judgements that such a PGN gives on moves of its game, by half-move, the first being 1. */
    Map<Integer, MoveJudgement> judgementsOf(String pgn);

    /** The evaluations that such a PGN gives of positions of its game, by the half-move that led to each. */
    Map<Integer, PositionEvaluation> evaluationsOf(String pgn);

    /** The comments that such a PGN makes on moves of its game, by half-move. */
    Map<Integer, String> commentsOf(String pgn);
}
