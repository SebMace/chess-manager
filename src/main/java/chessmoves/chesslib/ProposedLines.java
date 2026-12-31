package chessmoves.chesslib;

import chessmoves.domain.Move;
import chessmoves.ports.RecordedVariation;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the lines in parentheses of a PGN that this application wrote, and the half-move each one replaces: the
 * one written just before it. chesslib gives them flat, and numbers them wrongly from the second one on.
 */
final class ProposedLines {
    private static final Pattern TOKEN = Pattern.compile("[()]|[^\\s()]+");
    private static final Pattern MOVE_NUMBER = Pattern.compile("\\d+\\.+");

    private ProposedLines() {
    }

    static List<RecordedVariation> of(String pgn) {
        List<RecordedVariation> proposals = new ArrayList<>();
        List<Move> line = new ArrayList<>();
        int halfMoves = 0;
        int depth = 0;
        // The tags are set aside first: a player's name may hold a parenthesis.
        String movetext = RestOfLineComments.TAG.matcher(RestOfLineComments.removedFrom(pgn)).replaceAll(" ");
        Matcher token = TOKEN.matcher(movetext);
        while (token.find()) {
            String word = token.group();
            if (word.equals("(")) {
                depth++;
            } else if (word.equals(")")) {
                if (--depth == 0) {
                    proposals.add(new RecordedVariation(halfMoves, List.copyOf(line)));
                    line.clear();
                }
            } else if (!MOVE_NUMBER.matcher(word).matches()) {
                // The result closes the game after its last line: counting it changes no place.
                if (depth == 0) halfMoves++;
                else if (depth == 1) line.add(new Move(word));
            }
        }
        return proposals;
    }
}
