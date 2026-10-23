package acceptance.support;

import competition.domain.ClubId;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The clubs of one scenario of the Competition context, shared by its step classes through PicoContainer. */
public class ClubsByName {
    private final Map<String, ClubId> ids = new HashMap<>();

    /** The Competition context knows a club by its identifier only: the scenario gives each name its own. */
    public ClubId idOf(String name) {
        return ids.computeIfAbsent(name, ignored -> new ClubId(UUID.randomUUID()));
    }
}
