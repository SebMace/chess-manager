package chessmoves.domain;

import java.util.Arrays;
import java.util.Optional;

/** Which side stands better in a position, with the sign PGN writes for it after the move that led to it. */
public enum PositionEvaluation {
    EQUAL("$10"),
    UNCLEAR("$13"),
    WHITE_SLIGHTLY_BETTER("$14"),
    WHITE_CLEARLY_BETTER("$16"),
    WHITE_WINNING("$18"),
    BLACK_SLIGHTLY_BETTER("$15"),
    BLACK_CLEARLY_BETTER("$17"),
    BLACK_WINNING("$19");

    private final String written;

    PositionEvaluation(String written) {
        this.written = written;
    }

    public String written() {
        return written;
    }

    public static Optional<PositionEvaluation> writtenAs(String written) {
        return Arrays.stream(values()).filter(evaluation -> evaluation.written.equals(written)).findFirst();
    }
}
