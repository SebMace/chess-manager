package chessmoves.addvariation;

import chessmoves.chesslib.ChesslibPgnReader;
import chessmoves.chesslib.ChesslibRules;
import chessmoves.domain.GameId;
import chessmoves.domain.GameResult;
import chessmoves.domain.GameStillInProgress;
import chessmoves.domain.Move;
import chessmoves.domain.PlayedMove;
import chessmoves.domain.Players;
import chessmoves.domain.Position;
import chessmoves.domain.Variation;
import chessmoves.keepgame.KeepGame;
import chessmoves.ports.InMemoryKeptGames;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AddVariationTests {
    private final InMemoryKeptGames keptGames = new InMemoryKeptGames();
    private final AddVariation addVariation = new AddVariation(new ChesslibPgnReader(), new ChesslibRules(), keptGames);

    @Test
    void should_write_the_line_proposed_in_the_kept_game_without_touching_its_players_or_result() {
        GameId id = kept("e4", "e5", "Nf3");

        Optional<String> rewritten = addVariation.propose(id, 3, moves("Bc4"));

        String expected = """
                [Event "?"]
                [Site "?"]
                [Date "????.??.??"]
                [Round "?"]
                [White "Alice Bernard"]
                [Black "Hugo Dubois"]
                [Result "1-0"]

                1. e4 e5 2. Nf3 (2. Bc4) 1-0
                """;
        assertEquals(Optional.of(expected), rewritten);
        assertEquals(expected, keptGames.all().getFirst().pgn());
    }

    @Test
    void should_keep_the_lines_proposed_before_instead_of_other_moves() {
        GameId id = kept("e4", "e5", "Nf3");

        addVariation.propose(id, 3, moves("Bc4"));
        addVariation.propose(id, 1, moves("d4", "d5"));

        String pgn = keptGames.all().getFirst().pgn();
        assertEquals("1. e4 (1. d4 d5) 1... e5 2. Nf3 (2. Bc4) 1-0", pgn.substring(pgn.indexOf("\n\n")).strip());
    }

    @Test
    void should_answer_nothing_when_no_game_has_this_identifier() {
        assertEquals(Optional.empty(), addVariation.propose(GameId.random(), 1, moves("d4")));
        assertEquals(List.of(), keptGames.all());
    }

    @Test
    void should_refuse_a_line_on_a_game_still_being_entered() {
        KeepGame keepGame = new KeepGame(new ChesslibPgnReader(), new ChesslibRules(), keptGames);
        GameId id = keepGame.keep(moves("e4", "e5"), new Players("Alice Bernard", "Hugo Dubois"), GameResult.UNKNOWN).id();
        String saved = keptGames.all().getFirst().pgn();

        assertThrows(GameStillInProgress.class, () -> addVariation.propose(id, 1, moves("d4")));
        assertEquals(saved, keptGames.all().getFirst().pgn());
    }

    @Test
    void should_give_back_the_lines_proposed_with_the_position_each_move_leads_to() {
        GameId id = kept("e4");
        addVariation.propose(id, 1, moves("d4"));

        ProposedVariations proposed = addVariation.variationsOf(id).orElseThrow();

        assertEquals(keptGames.all().getFirst().pgn(), proposed.pgn());
        Position afterD4 = new Position("rnbqkbnr/pppppppp/8/8/3P4/8/PPP1PPPP/RNBQKBNR b KQkq d3 0 1");
        assertEquals(List.of(new Variation(1, List.of(new PlayedMove(new Move("d4"), afterD4)))), proposed.variations());
    }

    private GameId kept(String... sans) {
        KeepGame keepGame = new KeepGame(new ChesslibPgnReader(), new ChesslibRules(), keptGames);
        return keepGame.keep(moves(sans), new Players("Alice Bernard", "Hugo Dubois"), GameResult.WHITE_WINS).id();
    }

    private static List<Move> moves(String... sans) {
        return Stream.of(sans).map(Move::new).toList();
    }
}
