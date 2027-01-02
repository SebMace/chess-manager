package chessmoves.chesslib;

import chessmoves.domain.Annotations;
import chessmoves.domain.Move;
import chessmoves.domain.MoveJudgement;
import chessmoves.domain.PositionEvaluation;
import chessmoves.ports.RecordedVariation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads what chesslib drops from a PGN that this application wrote: the judgements and the comments of the moves, the evaluations of the positions, and the lines in
 * parentheses with the half-move each one replaces, the one written just before it. chesslib gives those lines flat,
 * and numbers them wrongly from the second one on.
 */
record WrittenMovetext(List<RecordedVariation> variations, Map<Integer, MoveJudgement> judgements,
        Map<Integer, PositionEvaluation> evaluations, Map<Integer, String> comments) {
    /** A comment and a tag come first: what they hold is not read as moves, lines or signs. */
    private static final Pattern TOKEN = Pattern.compile(
            "\\{(?<comment>[^}]*+)}|(?<tag>" + RestOfLineComments.TAG.pattern() + ")|[()]|[^\\s(){}]+");
    private static final Pattern MOVE_NUMBER = Pattern.compile("\\d+\\.+");
    /** A sign about the move before it or the position it led to, as PGN numbers them. */
    private static final Pattern SIGN = Pattern.compile("\\$\\d+");

    static WrittenMovetext of(String pgn) {
        List<RecordedVariation> variations = new ArrayList<>();
        Map<Integer, MoveJudgement> judgements = new HashMap<>();
        Map<Integer, PositionEvaluation> evaluations = new HashMap<>();
        Map<Integer, String> comments = new HashMap<>();
        List<Move> line = new ArrayList<>();
        Map<Integer, MoveJudgement> lineJudgements = new HashMap<>();
        Map<Integer, String> lineComments = new HashMap<>();
        int halfMoves = 0;
        int depth = 0;
        Matcher token = TOKEN.matcher(RestOfLineComments.removedFrom(pgn));
        while (token.find()) {
            String word = token.group();
            if (token.group("comment") != null) {
                if (depth == 0) comments.put(halfMoves, token.group("comment"));
                else if (depth == 1 && !line.isEmpty()) lineComments.put(line.size(), token.group("comment"));
            } else if (token.group("tag") != null) {
                continue;
            } else if (word.equals("(")) {
                depth++;
            } else if (word.equals(")")) {
                if (--depth == 0) {
                    variations.add(new RecordedVariation(halfMoves, List.copyOf(line),
                            new Annotations(lineJudgements, lineComments)));
                    line.clear();
                    lineJudgements.clear();
                    lineComments.clear();
                }
            } else if (SIGN.matcher(word).matches()) {
                int judged = depth == 0 ? halfMoves : line.size();
                Map<Integer, MoveJudgement> told = depth == 0 ? judgements : lineJudgements;
                if (depth <= 1) MoveJudgement.writtenAs(word).ifPresent(judgement -> told.put(judged, judgement));
                if (depth == 0) PositionEvaluation.writtenAs(word).ifPresent(evaluation -> evaluations.put(judged, evaluation));
            } else if (!MOVE_NUMBER.matcher(word).matches()) {
                // The result closes the game after its last line: counting it changes no place.
                if (depth == 0) halfMoves++;
                else if (depth == 1) line.add(new Move(word));
            }
        }
        return new WrittenMovetext(variations, judgements, evaluations, comments);
    }
}
