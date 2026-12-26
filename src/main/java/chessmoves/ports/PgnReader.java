package chessmoves.ports;

/** Reads the game that a PGN tells. It only reads: whether the moves are legal is for the rules to say. */
public interface PgnReader {
    RecordedGame read(String pgn);
}
