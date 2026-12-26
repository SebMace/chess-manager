package chessmoves.domain;

import java.util.Arrays;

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

    static GameResult writtenAs(String written) {
        return Arrays.stream(values()).filter(result -> result.written.equals(written)).findFirst().orElseThrow();
    }

    String written() {
        return written;
    }
}
