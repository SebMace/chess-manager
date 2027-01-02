package chessmoves.keptgames;

import chessmoves.domain.OwnerId;
import chessmoves.domain.Pgn;
import chessmoves.ports.KeptGames;

import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** A player consults the games kept, listed by the name of the white player, then of the black one. */
public class ConsultKeptGames {
    private static final Comparator<ListedGame> BY_PLAYERS =
            Comparator.<ListedGame, String>comparing(game -> game.players().white(), frenchIgnoringAccentsAndCapitals())
                    .thenComparing(game -> game.players().black(), frenchIgnoringAccentsAndCapitals());

    private final KeptGames keptGames;

    public ConsultKeptGames(KeptGames keptGames) {
        this.keptGames = keptGames;
    }

    private static Collator frenchIgnoringAccentsAndCapitals() {
        Collator collator = Collator.getInstance(Locale.FRENCH);
        collator.setStrength(Collator.PRIMARY);
        return collator;
    }

    public List<ListedGame> keptGames(OwnerId owner) {
        return keptGames.keptBy(owner).stream()
                .map(game -> new ListedGame(game.id(), Pgn.playersOf(game.pgn()), Pgn.resultOf(game.pgn()),
                        game.pgn()))
                .sorted(BY_PLAYERS)
                .toList();
    }
}
