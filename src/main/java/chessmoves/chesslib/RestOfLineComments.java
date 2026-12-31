package chessmoves.chesslib;

import java.util.regex.Pattern;

/**
 * Removes the comments that a PGN writes from a ";" to the end of its line. chesslib cuts the game at the first one,
 * without any error. In a tag value or in a comment between braces, a ";" is only a character.
 */
final class RestOfLineComments {
    static final Pattern TAG = Pattern.compile("\\[\\w+ \"[^\"\\\\]*+(?:\\\\.[^\"\\\\]*+)*+\"]");
    private static final Pattern KEPT_OR_COMMENT =
            Pattern.compile("(" + TAG.pattern() + "|\\{[^}]*+})|;[^\\r\\n]*+");

    private RestOfLineComments() {
    }

    static String removedFrom(String pgn) {
        return KEPT_OR_COMMENT.matcher(pgn).replaceAll("$1");
    }
}
