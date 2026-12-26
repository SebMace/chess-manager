package chessmoves.domain;

/** A pawn reaches the last rank and the player has not said which piece it becomes. */
public class PromotionChoiceMissing extends RuntimeException {
    public PromotionChoiceMissing(BoardMove move) {
        super("The piece the pawn becomes on " + move.to() + " must be chosen");
    }
}
