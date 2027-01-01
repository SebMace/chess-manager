package chessmoves.ports;

import chessmoves.domain.ChessRules;
import chessmoves.domain.Game;

/** Rebuilds the game of a PGN written by this application, with everything it was annotated with. */
public final class AnnotatedGame {
    private AnnotatedGame() {
    }

    public static Game readFrom(String pgn, PgnReader reader, ChessRules rules) {
        RecordedGame recorded = reader.read(pgn);
        Game game = Game.startingFrom(recorded.startingPosition());
        recorded.moves().forEach(move -> game.play(move, rules));
        reader.variationsOf(pgn).forEach(proposed -> game.propose(proposed.moves(), proposed.insteadOfMove(), rules));
        reader.judgementsOf(pgn).forEach(game::judge);
        return game;
    }
}
