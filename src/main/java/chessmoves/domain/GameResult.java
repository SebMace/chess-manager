package chessmoves.domain;

/** How a game ended, as a PGN writes it. */
public enum GameResult {
    WHITE_WINS("1-0"),
    BLACK_WINS("0-1"),
    DRAW("1/2-1/2"),
    UNKNOWN("*");

    private final String written;

    GameResult(String written) {
        this.written = written;
    }

    String written() {
        return written;
    }
}
