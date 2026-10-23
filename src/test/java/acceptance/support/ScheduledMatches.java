package acceptance.support;

import competition.ports.InMemoryMatchRepository;

/** The matches scheduled in one scenario and the repository holding them, shared by its step classes through PicoContainer. */
public class ScheduledMatches {
    private final InMemoryMatchRepository matches = new InMemoryMatchRepository();

    public InMemoryMatchRepository repository() { return matches; }
}
