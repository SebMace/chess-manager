package chessmoves.addvariation;

import chessmoves.domain.Variation;

import java.util.List;

/** The lines proposed on a kept game, with the PGN that keeps them. */
public record ProposedVariations(String pgn, List<Variation> variations) {
}
