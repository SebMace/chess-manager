package chessmoves.domain;

import java.util.UUID;

/** Whose kept games they are: a player sees and changes their own games only (ADR 0047). */
public record OwnerId(UUID value) {
    public static OwnerId of(String value) {
        return new OwnerId(UUID.fromString(value));
    }
}
