package chessmoves.domain;

/** A PGN writes a comment between braces: the comment cannot hold the one that closes it. */
public class UnwritableComment extends RuntimeException {
    public UnwritableComment() {
        super("A comment cannot hold a closing brace");
    }
}
