package competition.domain;

import java.util.Optional;

/** A player of a match: Competition keeps their name and their rating, if they have one, as they were that day. */
public record Player(FfeId ffeId, String name, Optional<Integer> rating) {
}
