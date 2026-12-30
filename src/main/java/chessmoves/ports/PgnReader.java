package chessmoves.ports;

import java.util.List;

/** Reads the game that a PGN tells. It only reads: whether the moves are legal is for the rules to say. */
public interface PgnReader {
    RecordedGame read(String pgn);

    /** The lines that a PGN written by this application proposes instead of moves of its game. */
    List<RecordedVariation> variationsOf(String pgn);
}
