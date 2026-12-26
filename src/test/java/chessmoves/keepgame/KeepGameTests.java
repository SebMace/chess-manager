package chessmoves.keepgame;

import chessmoves.chesslib.ChesslibPgnReader;
import chessmoves.chesslib.ChesslibRules;
import chessmoves.domain.GameId;
import chessmoves.domain.GameResult;
import chessmoves.domain.IllegalMove;
import chessmoves.domain.Move;
import chessmoves.domain.Players;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class KeepGameTests {
    private final Map<GameId, String> kept = new LinkedHashMap<>();
    private final KeepGame keepGame = new KeepGame(new ChesslibRules(), kept::put);

    private static List<Move> moves(String sans) {
        return Arrays.stream(sans.split(" ")).map(Move::new).toList();
    }

    @Test
    void keeps_the_game_as_a_complete_pgn() {
        GameId id = keepGame.keep(moves("e4 e5 Nf3"), new Players("Alice Bernard", "Hugo Dubois"),
                GameResult.WHITE_WINS).id();

        assertEquals("""
                [Event "?"]
                [Site "?"]
                [Date "????.??.??"]
                [Round "?"]
                [White "Alice Bernard"]
                [Black "Hugo Dubois"]
                [Result "1-0"]

                1. e4 e5 2. Nf3 1-0
                """, kept.get(id));
    }

    @Test
    void gives_back_the_pgn_it_kept() {
        KeptGame game = keepGame.keep(moves("e4"), new Players("A", "B"), GameResult.UNKNOWN);

        assertEquals(kept.get(game.id()), game.pgn());
    }

    @ParameterizedTest
    @CsvSource({"BLACK_WINS, 0-1", "DRAW, 1/2-1/2", "UNKNOWN, *"})
    void ends_the_moves_with_the_result(GameResult result, String written) {
        GameId id = keepGame.keep(moves("e4"), new Players("A", "B"), result).id();

        assertTrue(kept.get(id).contains("[Result \"" + written + "\"]"));
        assertTrue(kept.get(id).endsWith("1. e4 " + written + "\n"));
    }

    @Test
    void writes_a_player_left_blank_as_unknown() {
        GameId id = keepGame.keep(moves("e4"), new Players("  ", null), GameResult.UNKNOWN).id();

        assertTrue(kept.get(id).contains("[White \"?\"]\n[Black \"?\"]"), kept.get(id));
    }

    @Test
    void keeps_a_name_from_breaking_the_tags() {
        GameId id = keepGame.keep(moves("e4"), new Players("Jean \"le Fou\"\nPetit", "a\\b"), GameResult.UNKNOWN).id();

        assertTrue(kept.get(id).contains("[White \"Jean \\\"le Fou\\\" Petit\"]\n[Black \"a\\\\b\"]"), kept.get(id));
        assertEquals(moves("e4"), new ChesslibPgnReader().read(kept.get(id)).moves());
    }

    @Test
    void keeps_nothing_of_a_game_with_an_illegal_move() {
        assertThrows(IllegalMove.class,
                () -> keepGame.keep(moves("e5"), new Players("A", "B"), GameResult.UNKNOWN));

        assertTrue(kept.isEmpty());
    }
}
