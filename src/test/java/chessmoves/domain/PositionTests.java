package chessmoves.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PositionTests {
    @Test
    void should_number_a_move_of_white_with_one_dot() {
        assertEquals("1. Nf3", Position.STANDARD.numbered(new Move("Nf3")));
    }

    @Test
    void should_number_a_move_of_black_with_three_dots() {
        Position afterNf3 = new Position("rnbqkbnr/pppppppp/8/8/8/5N2/PPPPPPPP/RNBQKB1R b KQkq - 1 1");

        assertEquals("1... Nf6", afterNf3.numbered(new Move("Nf6")));
    }

    @Test
    void should_number_a_move_with_the_move_number_of_the_position() {
        Position afterNf6 = new Position("rnbqkb1r/pppppppp/5n2/8/8/5N2/PPPPPPPP/RNBQKB1R w KQkq - 2 2");

        assertEquals("2. e5", afterNf6.numbered(new Move("e5")));
    }
}
