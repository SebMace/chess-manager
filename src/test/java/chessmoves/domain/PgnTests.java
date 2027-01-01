package chessmoves.domain;

import org.junit.jupiter.api.Test;

import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PgnTests {
    @Test
    void tells_the_players_and_the_result_of_the_game_it_writes() {
        Players players = new Players("Jean \"le Fou\" [Gien]", "a\\b",
                OptionalInt.of(1850), OptionalInt.empty());
        String pgn = Game.startingFrom(Position.STANDARD).pgn(players, GameResult.DRAW);

        assertEquals(players, Pgn.playersOf(pgn));
        assertEquals(GameResult.DRAW, Pgn.resultOf(pgn));
    }
}
