package chessmoves.ports;

/** The text is not a PGN that tells one game. */
public class UnreadablePgn extends RuntimeException {
    public UnreadablePgn(String message) {
        super(message);
    }
}
