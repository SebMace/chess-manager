package chessmoves.keptgames;

import java.util.UUID;
import chessmoves.domain.OwnerId;
import chessmoves.domain.Game;
import chessmoves.domain.GameId;
import chessmoves.domain.GameResult;
import chessmoves.domain.Players;
import chessmoves.domain.Position;
import chessmoves.ports.InMemoryKeptGames;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ConsultKeptGamesTests {
    private static final OwnerId PLAYER = new OwnerId(new UUID(0, 7));

    private final InMemoryKeptGames keptGames = new InMemoryKeptGames();
    private final ConsultKeptGames consultKeptGames = new ConsultKeptGames(keptGames);

    private ListedGame keep(String white, String black, GameResult result) {
        GameId id = GameId.random();
        Players players = new Players(white, black);
        String pgn = Game.startingFrom(Position.STANDARD).pgn(players, result);
        keptGames.keep(PLAYER, id, pgn);
        return new ListedGame(id, players, result, pgn);
    }

    @Test
    void lists_nothing_when_no_game_is_kept() {
        assertEquals(List.of(), consultKeptGames.keptGames(PLAYER));
    }

    @Test
    void lists_the_games_by_the_names_of_their_players() {
        ListedGame hugo = keep("Hugo", "Alice", GameResult.UNKNOWN);
        ListedGame aliceAgainstZoe = keep("alice", "Zoé", GameResult.DRAW);
        ListedGame aliceAgainstBob = keep("Alice", "Bob", GameResult.WHITE_WINS);

        assertEquals(List.of(aliceAgainstBob, aliceAgainstZoe, hugo), consultKeptGames.keptGames(PLAYER));
    }

    @Test
    void lists_an_accented_name_where_a_french_reader_looks_for_it() {
        ListedGame zoe = keep("Zoé", "Alice", GameResult.UNKNOWN);
        ListedGame eric = keep("Éric", "Alice", GameResult.UNKNOWN);
        ListedGame alice = keep("Alice", "Bob", GameResult.UNKNOWN);

        assertEquals(List.of(alice, eric, zoe), consultKeptGames.keptGames(PLAYER));
    }
}
