package chessmoves.domain;

import java.util.UUID;

/** The identity of a kept game. */
public record GameId(UUID value) {
    public static GameId random() {
        return new GameId(UUID.randomUUID());
    }
}
