package chessmoves.addvariation;

import java.util.UUID;
import chessmoves.domain.OwnerId;
import chessmoves.chesslib.ChesslibPgnReader;
import chessmoves.chesslib.ChesslibRules;
import chessmoves.domain.Annotations;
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
    private static final OwnerId PLAYER = new OwnerId(new UUID(0, 7));

    private final InMemoryKeptGames keptGames = new InMemoryKeptGames();
    private final AddVariation addVariation = new AddVariation(new ChesslibPgnReader(), new ChesslibRules(), keptGames);

    @Test
    void should_write_the_line_proposed_in_the_kept_game_without_touching_its_players_or_result() {
        GameId id = kept("e4", "e5", "Nf3");

        Optional<String> rewritten = addVariation.propose(PLAYER, id, 3, moves("Bc4"));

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
        assertEquals(expected, keptGames.keptBy(PLAYER).getFirst().pgn());
    }

    @Test
    void should_keep_the_lines_proposed_before_instead_of_other_moves() {
        GameId id = kept("e4", "e5", "Nf3");

        addVariation.propose(PLAYER, id, 3, moves("Bc4"));
        addVariation.propose(PLAYER, id, 1, moves("d4", "d5"));

        String pgn = keptGames.keptBy(PLAYER).getFirst().pgn();
        assertEquals("1. e4 (1. d4 d5) 1... e5 2. Nf3 (2. Bc4) 1-0", pgn.substring(pgn.indexOf("\n\n")).strip());
    }

    @Test
    void should_answer_nothing_when_no_game_has_this_identifier() {
        assertEquals(Optional.empty(), addVariation.propose(PLAYER, GameId.random(), 1, moves("d4")));
        assertEquals(List.of(), keptGames.keptBy(PLAYER));
    }

    @Test
    void should_refuse_a_line_on_a_game_still_being_entered() {
        KeepGame keepGame = new KeepGame(new ChesslibPgnReader(), new ChesslibRules(), keptGames);
        GameId id = keepGame.keep(PLAYER, moves("e4", "e5"), new Players("Alice Bernard", "Hugo Dubois"), GameResult.UNKNOWN).id();
        String saved = keptGames.keptBy(PLAYER).getFirst().pgn();

        assertThrows(GameStillInProgress.class, () -> addVariation.propose(PLAYER, id, 1, moves("d4")));
        assertEquals(saved, keptGames.keptBy(PLAYER).getFirst().pgn());
    }

    @Test
    void should_give_back_the_lines_proposed_with_the_position_each_move_leads_to() {
        GameId id = kept("e4");
        addVariation.propose(PLAYER, id, 1, moves("d4"));

        ProposedVariations proposed = addVariation.variationsOf(PLAYER, id).orElseThrow();

        assertEquals(keptGames.keptBy(PLAYER).getFirst().pgn(), proposed.pgn());
        Position afterD4 = new Position("rnbqkbnr/pppppppp/8/8/3P4/8/PPP1PPPP/RNBQKBNR b KQkq d3 0 1");
        assertEquals(List.of(new Variation(1, List.of(new PlayedMove(new Move("d4"), afterD4)), Annotations.NONE)), proposed.variations());
    }

    @Test
    void should_keep_what_was_said_about_a_variation_that_goes_on_and_about_the_others() {
        GameId id = kept("e4", "e5");
        keptGames.rewrite(PLAYER, id, keptGames.keptBy(PLAYER).getFirst().pgn()
                .replace("1. e4 e5", "1. e4 (1. d4 $1 {Autre centre.}) 1... e5 (1... c5 $5)"));

        addVariation.propose(PLAYER, id, 1, moves("d4", "d5"));

        String pgn = keptGames.keptBy(PLAYER).getFirst().pgn();
        assertEquals("1. e4 (1. d4 $1 {Autre centre.} 1... d5) 1... e5 (1... c5 $5) 1-0",
                pgn.substring(pgn.indexOf("\n\n")).strip());
    }

    private GameId kept(String... sans) {
        KeepGame keepGame = new KeepGame(new ChesslibPgnReader(), new ChesslibRules(), keptGames);
        return keepGame.keep(PLAYER, moves(sans), new Players("Alice Bernard", "Hugo Dubois"), GameResult.WHITE_WINS).id();
    }

    private static List<Move> moves(String... sans) {
        return Stream.of(sans).map(Move::new).toList();
    }
}
