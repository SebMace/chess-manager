package chessmoves.keptgames;

import chessmoves.domain.Pgn;
import chessmoves.ports.KeptGames;

import java.util.Comparator;
import java.util.List;

/** A player consults the games kept, listed by the name of the white player, then of the black one. */
public class ConsultKeptGames {
    private static final Comparator<ListedGame> BY_PLAYERS =
            Comparator.<ListedGame, String>comparing(game -> game.players().white(), String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(game -> game.players().black(), String.CASE_INSENSITIVE_ORDER);

    private final KeptGames keptGames;

    public ConsultKeptGames(KeptGames keptGames) {
        this.keptGames = keptGames;
    }

    public List<ListedGame> keptGames() {
        return keptGames.all().stream()
                .map(game -> new ListedGame(game.id(), Pgn.playersOf(game.pgn()), Pgn.resultOf(game.pgn()),
                        game.pgn()))
                .sorted(BY_PLAYERS)
                .toList();
    }
}
