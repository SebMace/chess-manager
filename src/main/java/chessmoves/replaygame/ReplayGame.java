package chessmoves.replaygame;

import chessmoves.domain.ChessRules;
import chessmoves.domain.Game;
import chessmoves.ports.PgnReader;
import chessmoves.ports.RecordedGame;

/** Replays the game that a PGN tells, move by move, from its starting position. */
public class ReplayGame {
    private final PgnReader pgnReader;
    private final ChessRules rules;

    public ReplayGame(PgnReader pgnReader, ChessRules rules) {
        this.pgnReader = pgnReader;
        this.rules = rules;
    }

    public ReplayedGame replay(String pgn) {
        RecordedGame recorded = pgnReader.read(pgn);
        Game game = Game.startingFrom(recorded.startingPosition());
        recorded.moves().forEach(move -> game.play(move, rules));
        return new ReplayedGame(game, recorded.result());
    }
}
