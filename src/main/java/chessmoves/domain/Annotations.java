package chessmoves.domain;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** What the player says about the moves of one line, the game or a variation, by half-move of that line from 1. */
public record Annotations(Map<Integer, MoveJudgement> judgements, Map<Integer, String> comments) {
    public static final Annotations NONE = new Annotations(Map.of(), Map.of());

    public Annotations {
        judgements = Map.copyOf(judgements);
        comments = Map.copyOf(comments);
    }

    Annotations judging(int move, MoveJudgement judgement) {
        return new Annotations(with(judgements, judged -> judged.put(move, judgement)), comments);
    }

    Annotations withoutJudgementOf(int move) {
        return new Annotations(with(judgements, judged -> judged.remove(move)), comments);
    }

    /** A PGN tells a comment on one line. A blank comment withdraws the one made before. */
    Annotations commenting(int move, String comment) {
        String written = comment.strip().replaceAll("\\s+", " ");
        if (written.contains("}")) {
            throw new UnwritableComment();
        }
        return new Annotations(judgements, with(comments, commented -> {
            if (written.isEmpty()) {
                commented.remove(move);
            } else {
                commented.put(move, written);
            }
        }));
    }

    /** Those of the first moves only, when the line changes after them. */
    Annotations ofTheFirst(int moves) {
        return new Annotations(upTo(moves, judgements), upTo(moves, comments));
    }

    private static <T> Map<Integer, T> with(Map<Integer, T> told, Consumer<Map<Integer, T>> change) {
        Map<Integer, T> changed = new HashMap<>(told);
        change.accept(changed);
        return changed;
    }

    private static <T> Map<Integer, T> upTo(int moves, Map<Integer, T> told) {
        return told.entrySet().stream()
                .filter(annotated -> annotated.getKey() <= moves)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }
}
