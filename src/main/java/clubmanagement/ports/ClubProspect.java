package clubmanagement.ports;

import java.util.Optional;

/** A prospect of a club as the administrator reads them: a person interested in it, and their email if they gave one. */
public record ClubProspect(String firstName, String lastName, Optional<String> email) {
}
