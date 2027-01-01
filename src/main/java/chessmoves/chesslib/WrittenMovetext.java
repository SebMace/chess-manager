package chessmoves.chesslib;

import chessmoves.domain.Move;
import chessmoves.domain.MoveJudgement;
import chessmoves.ports.RecordedVariation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads what chesslib drops from a PGN that this application wrote: the judgements of the moves, and the lines in
 * parentheses with the half-move each one replaces, the one written just before it. chesslib gives those lines flat,
 * and numbers them wrongly from the second one on.
 */
record WrittenMovetext(List<RecordedVariation> variations, Map<Integer, MoveJudgement> judgements) {
    private static final Pattern TOKEN = Pattern.compile("[()]|[^\\s()]+");
    private static final Pattern MOVE_NUMBER = Pattern.compile("\\d+\\.+");
    /** A sign about the move before it, as PGN numbers them. */
    private static final Pattern SIGN = Pattern.compile("\\$\\d+");

    static WrittenMovetext of(String pgn) {
        List<RecordedVariation> variations = new ArrayList<>();
        Map<Integer, MoveJudgement> judgements = new HashMap<>();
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
                    variations.add(new RecordedVariation(halfMoves, List.copyOf(line)));
                    line.clear();
                }
            } else if (SIGN.matcher(word).matches()) {
                int judged = halfMoves;
                if (depth == 0) MoveJudgement.writtenAs(word).ifPresent(judgement -> judgements.put(judged, judgement));
            } else if (!MOVE_NUMBER.matcher(word).matches()) {
                // The result closes the game after its last line: counting it changes no place.
                if (depth == 0) halfMoves++;
                else if (depth == 1) line.add(new Move(word));
            }
        }
        return new WrittenMovetext(variations, judgements);
    }
}
