package chessmoves.chesslib;

import chessmoves.domain.Annotations;
import chessmoves.domain.Move;
import chessmoves.domain.MoveJudgement;
import chessmoves.domain.PositionEvaluation;
import chessmoves.ports.RecordedVariation;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WrittenMovetextTests {
    @Test
    void should_read_the_annotations_of_a_variation_on_the_move_they_follow() {
        WrittenMovetext written = WrittenMovetext.of(
                "1. e4 $1 (1. d4 $2 {Autre (centre).} 1... d5 $5) 1... e5 {Classique.} 2. Nf3 1-0");

        assertEquals(List.of(new RecordedVariation(1, List.of(new Move("d4"), new Move("d5")), new Annotations(
                Map.of(1, MoveJudgement.BAD, 2, MoveJudgement.INTERESTING), Map.of(1, "Autre (centre).")))),
                written.variations());
        assertEquals(Map.of(1, MoveJudgement.GOOD), written.judgements());
        assertEquals(Map.of(2, "Classique."), written.comments());
    }

    @Test
    void should_keep_the_annotations_of_each_variation_apart() {
        WrittenMovetext written = WrittenMovetext.of("1. e4 (1. d4 $1) 1... e5 (1... c5) 1-0");

        assertEquals(List.of(
                new RecordedVariation(1, List.of(new Move("d4")), new Annotations(Map.of(1, MoveJudgement.GOOD), Map.of())),
                new RecordedVariation(2, List.of(new Move("c5")), Annotations.NONE)), written.variations());
    }

    @Test
    void should_leave_out_the_annotations_of_a_variation_inside_a_variation() {
        WrittenMovetext written = WrittenMovetext.of("1. e4 (1. d4 d5 (1... Nf6 $1 {Indienne.}) 2. c4 $5) 1... e5 1-0");

        assertEquals(List.of(new RecordedVariation(1, List.of(new Move("d4"), new Move("d5"), new Move("c4")),
                new Annotations(Map.of(3, MoveJudgement.INTERESTING), Map.of()))), written.variations());
    }

    @Test
    void should_leave_out_a_comment_written_before_the_first_move_of_a_variation() {
        WrittenMovetext written = WrittenMovetext.of("1. e4 ({Ou bien} 1. d4) 1... e5 1-0");

        assertEquals(List.of(new RecordedVariation(1, List.of(new Move("d4")), Annotations.NONE)), written.variations());
    }

    @Test
    void should_read_the_evaluation_of_a_position_apart_from_the_judgement_of_its_move() {
        WrittenMovetext written = WrittenMovetext.of("1. e4 $1 $14 {Centre.} 1... e5 $10 (1... c5 $13) 2. Nf3 $2 1-0");

        assertEquals(Map.of(1, PositionEvaluation.WHITE_SLIGHTLY_BETTER, 2, PositionEvaluation.EQUAL), written.evaluations());
        assertEquals(Map.of(1, MoveJudgement.GOOD, 3, MoveJudgement.BAD), written.judgements());
    }
}
