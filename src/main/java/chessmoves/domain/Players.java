package chessmoves.domain;

import java.util.OptionalInt;

/**
 * The two players, as a score sheet gives them. A name left blank is unknown, written "?" in a PGN. A rating is told
 * or not; a player left unnamed, written "NN", has none, since it would help to tell who they are.
 */
public record Players(String white, String black, OptionalInt whiteElo, OptionalInt blackElo) {
    private static final String UNKNOWN = "?";
    private static final String UNNAMED = "NN";

    public Players {
        white = oneLine(white);
        black = oneLine(black);
        whiteElo = ratingOf(white, whiteElo);
        blackElo = ratingOf(black, blackElo);
    }

    /** Players whose ratings are not told. */
    public Players(String white, String black) {
        this(white, black, OptionalInt.empty(), OptionalInt.empty());
    }

    /**
     * Whether these players leave unchanged those already set: a player left unnamed, or named by both last and first
     * name. A side saved with less than that may still be completed.
     */
    public boolean keeps(Players saved) {
        return keeps(white, whiteElo, saved.white, saved.whiteElo)
                && keeps(black, blackElo, saved.black, saved.blackElo);
    }

    private static boolean keeps(String name, OptionalInt rating, String savedName, OptionalInt savedRating) {
        boolean set = savedName.equals(UNNAMED) || savedName.contains(", ");
        return !set || (name.equals(savedName) && rating.equals(savedRating));
    }

    private static String oneLine(String name) {
        return name == null || name.isBlank() ? UNKNOWN : name.strip().replaceAll("\\s+", " ");
    }

    private static OptionalInt ratingOf(String name, OptionalInt rating) {
        if (rating.isPresent() && rating.getAsInt() <= 0) {
            throw new ImpossibleRating();
        }
        return name.equals(UNNAMED) ? OptionalInt.empty() : rating;
    }
}
