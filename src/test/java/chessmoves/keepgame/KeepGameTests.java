package chessmoves.keepgame;

import java.util.UUID;
import chessmoves.domain.OwnerId;
import chessmoves.chesslib.ChesslibPgnReader;
import chessmoves.chesslib.ChesslibRules;
import chessmoves.domain.GameId;
import chessmoves.domain.GameResult;
import chessmoves.domain.IllegalMove;
import chessmoves.domain.Move;
import chessmoves.domain.Players;
import chessmoves.ports.InMemoryKeptGames;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class KeepGameTests {
    private static final OwnerId PLAYER = new OwnerId(new UUID(0, 7));

    private final InMemoryKeptGames keptGames = new InMemoryKeptGames();
    private final KeepGame keepGame = new KeepGame(new ChesslibPgnReader(), new ChesslibRules(), keptGames);

    private static List<Move> moves(String sans) {
        return Arrays.stream(sans.split(" ")).map(Move::new).toList();
    }

    private String pgnOf(GameId id) {
        return keptGames.keptBy(PLAYER).stream().filter(game -> game.id().equals(id)).findFirst().orElseThrow().pgn();
    }

    @Test
    void keeps_the_game_as_a_complete_pgn() {
        GameId id = keepGame.keep(PLAYER, moves("e4 e5 Nf3"), new Players("Alice Bernard", "Hugo Dubois"),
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
                """, pgnOf(id));
    }

    @Test
    void gives_back_the_pgn_it_kept() {
        KeptGame game = keepGame.keep(PLAYER, moves("e4"), new Players("A", "B"), GameResult.UNKNOWN);

        assertEquals(pgnOf(game.id()), game.pgn());
    }

    @ParameterizedTest
    @CsvSource({"BLACK_WINS, 0-1", "DRAW, 1/2-1/2", "UNKNOWN, *"})
    void ends_the_moves_with_the_result(GameResult result, String written) {
        GameId id = keepGame.keep(PLAYER, moves("e4"), new Players("A", "B"), result).id();

        assertTrue(pgnOf(id).contains("[Result \"" + written + "\"]"));
        assertTrue(pgnOf(id).endsWith("1. e4 " + written + "\n"));
    }

    @ParameterizedTest
    @CsvSource({"f3 e5 g4 Qh4#, 0-1", "e4 e5 Bc4 Nc6 Qh5 Nf6 Qxf7#, 1-0"})
    void gives_a_game_ended_by_checkmate_to_its_winner_whatever_is_told(String sans, String written) {
        GameId id = keepGame.keep(PLAYER, moves(sans), new Players("A", "B"), GameResult.DRAW).id();

        assertTrue(pgnOf(id).contains("[Result \"" + written + "\"]"), pgnOf(id));
        assertTrue(pgnOf(id).endsWith("# " + written + "\n"), pgnOf(id));
    }

    @Test
    void writes_a_player_left_blank_as_unknown() {
        GameId id = keepGame.keep(PLAYER, moves("e4"), new Players("  ", null), GameResult.UNKNOWN).id();

        assertTrue(pgnOf(id).contains("[White \"?\"]\n[Black \"?\"]"), pgnOf(id));
    }

    @Test
    void keeps_a_name_from_breaking_the_tags() {
        GameId id = keepGame.keep(PLAYER, moves("e4"), new Players("Jean \"le Fou\"\nPetit", "a\\b"), GameResult.UNKNOWN).id();

        assertTrue(pgnOf(id).contains("[White \"Jean \\\"le Fou\\\" Petit\"]\n[Black \"a\\\\b\"]"), pgnOf(id));
        assertEquals(moves("e4"), new ChesslibPgnReader().read(pgnOf(id)).moves());
    }

    @Test
    void keeps_nothing_of_a_game_with_an_illegal_move() {
        assertThrows(IllegalMove.class,
                () -> keepGame.keep(PLAYER, moves("e5"), new Players("A", "B"), GameResult.UNKNOWN));

        assertTrue(keptGames.keptBy(PLAYER).isEmpty());
    }

    private final Players players = new Players("A", "B");

    @Test
    void keeps_an_unfinished_game_again_under_the_same_identity() {
        GameId id = keepGame.keep(PLAYER, moves("e4"), players, GameResult.UNKNOWN).id();

        KeptGame again = keepGame.keepAgain(PLAYER, id, moves("e4 e5"), players, GameResult.DRAW).orElseThrow();

        assertEquals(id, again.id());
        assertEquals(1, keptGames.keptBy(PLAYER).size());
        assertEquals(again.pgn(), pgnOf(id));
        assertTrue(again.pgn().endsWith("1. e4 e5 1/2-1/2\n"));
    }

    @Test
    void keeps_the_variations_of_the_moves_that_stay() {
        GameId id = GameId.random();
        keptGames.keep(PLAYER, id, keptPgn("1. e4 (1. d4) 1... e5 2. Nf3 (2. Bc4) *"));

        String again = keepGame.keepAgain(PLAYER, id, moves("e4 e5 Nc3 Nc6"), players, GameResult.UNKNOWN).orElseThrow().pgn();

        assertTrue(again.endsWith("1. e4 (1. d4) 1... e5 2. Nc3 Nc6 *\n"), again);
    }

    @Test
    void does_not_write_over_a_game_that_is_over() {
        KeptGame over = keepGame.keep(PLAYER, moves("e4 e5"), players, GameResult.WHITE_WINS);

        assertThrows(GameAlreadyOver.class,
                () -> keepGame.keepAgain(PLAYER, over.id(), moves("e4"), players, GameResult.UNKNOWN));

        assertEquals(over.pgn(), pgnOf(over.id()));
    }

    @Test
    void keeps_nothing_again_of_a_game_that_is_not_kept() {
        assertTrue(keepGame.keepAgain(PLAYER, GameId.random(), moves("e4"), players, GameResult.UNKNOWN).isEmpty());
        assertTrue(keptGames.keptBy(PLAYER).isEmpty());
    }

    private static String keptPgn(String movetext) {
        return """
                [Event "?"]
                [Site "?"]
                [Date "????.??.??"]
                [Round "?"]
                [White "A"]
                [Black "B"]
                [Result "*"]

                %s
                """.formatted(movetext);
    }
}
