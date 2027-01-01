package chessmoves.domain;

import java.util.Optional;
import java.util.OptionalInt;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The tags of a PGN that this application wrote: how a value is escaped in one, and how it is read back. */
public final class Pgn {
    private Pgn() {
    }

    public static Players playersOf(String pgn) {
        return new Players(tag(pgn, "White"), tag(pgn, "Black"), rating(pgn, "WhiteElo"), rating(pgn, "BlackElo"));
    }

    public static GameResult resultOf(String pgn) {
        return GameResult.writtenAs(tag(pgn, "Result"));
    }

    static String tagValue(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static OptionalInt rating(String pgn, String name) {
        return optionalTag(pgn, name).map(value -> OptionalInt.of(Integer.parseInt(value))).orElse(OptionalInt.empty());
    }

    private static String tag(String pgn, String name) {
        return optionalTag(pgn, name)
                .orElseThrow(() -> new IllegalArgumentException("The PGN has no " + name + " tag"));
    }

    private static Optional<String> optionalTag(String pgn, String name) {
        Matcher tag = Pattern.compile("\\[" + name + " \"((?:\\\\.|[^\"\\\\])*)\"]").matcher(pgn);
        return tag.find() ? Optional.of(tag.group(1).replaceAll("\\\\(.)", "$1")) : Optional.empty();
    }
}
