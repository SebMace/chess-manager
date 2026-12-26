package chessmoves.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IllegalMoveTests {
    @Test
    void should_name_the_move_as_a_score_sheet_writes_it() {
        Position afterNf3 = new Position("rnbqkbnr/pppppppp/8/8/8/5N2/PPPPPPPP/RNBQKB1R b KQkq - 1 1");

        IllegalMove refusal = new IllegalMove(afterNf3, new Move("e4"));

        assertEquals("The move 1... e4 is illegal", refusal.getMessage());
        assertEquals("1... e4", refusal.numberedMove());
    }
}
