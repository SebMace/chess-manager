package chessmoves.domain;

import java.util.Arrays;
import java.util.Optional;

/** How good a move was, with the sign PGN writes for it. */
public enum MoveJudgement {
    VERY_GOOD("$3"),
    GOOD("$1"),
    INTERESTING("$5"),
    DUBIOUS("$6"),
    BAD("$2"),
    VERY_BAD("$4");

    private final String written;

    MoveJudgement(String written) {
        this.written = written;
    }

    public String written() {
        return written;
    }

    public static Optional<MoveJudgement> writtenAs(String written) {
        return Arrays.stream(values()).filter(judgement -> judgement.written.equals(written)).findFirst();
    }
}
