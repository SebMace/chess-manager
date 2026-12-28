package chessmoves.domain;

/** The names of the two players, as a score sheet gives them. A name left blank is unknown, written "?" in a PGN. */
public record Players(String white, String black) {
    private static final String UNKNOWN = "?";

    public Players {
        white = oneLine(white);
        black = oneLine(black);
    }

    private static String oneLine(String name) {
        return name == null || name.isBlank() ? UNKNOWN : name.strip().replaceAll("\\s+", " ");
    }
}
