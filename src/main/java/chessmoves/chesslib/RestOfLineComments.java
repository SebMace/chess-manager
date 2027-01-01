package chessmoves.chesslib;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Removes the comments that a PGN writes from a ";" to the end of its line. chesslib cuts the game at the first one,
 * without any error. In a tag value or in a comment between braces, a ";" is only a character.
 */
final class RestOfLineComments {
    static final Pattern TAG = Pattern.compile("\\[\\w+ \"[^\"\\\\]*+(?:\\\\.[^\"\\\\]*+)*+\"]");
    private static final Pattern KEPT_OR_COMMENT =
            Pattern.compile("(" + TAG.pattern() + "|\\{[^}]*+})|;[^\\r\\n]*+");

    private static final Pattern TAG_OR_BRACED_COMMENT = Pattern.compile("(" + TAG.pattern() + ")|\\{[^}]*+}");

    private RestOfLineComments() {
    }

    /** The text without its comments between braces, whose words chesslib must not take for the game's. */
    static String withoutBracedComments(String pgn) {
        return TAG_OR_BRACED_COMMENT.matcher(pgn).replaceAll(found -> found.group(1) == null ? " " : Matcher.quoteReplacement(found.group(1)));
    }

    static String removedFrom(String pgn) {
        return KEPT_OR_COMMENT.matcher(pgn).replaceAll("$1");
    }
}
