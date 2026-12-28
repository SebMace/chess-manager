package chessmoves.domain;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The tags of a PGN that this application wrote: how a value is escaped in one, and how it is read back. */
public final class Pgn {
    private Pgn() {
    }

    public static Players playersOf(String pgn) {
        return new Players(tag(pgn, "White"), tag(pgn, "Black"));
    }

    public static GameResult resultOf(String pgn) {
        return GameResult.writtenAs(tag(pgn, "Result"));
    }

    static String tagValue(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String tag(String pgn, String name) {
        Matcher tag = Pattern.compile("\\[" + name + " \"((?:\\\\.|[^\"\\\\])*)\"]").matcher(pgn);
        if (!tag.find()) {
            throw new IllegalArgumentException("The PGN has no " + name + " tag");
        }
        return tag.group(1).replaceAll("\\\\(.)", "$1");
    }
}
