package competition.ports;

class InMemoryMatchRepositoryTests extends MatchRepositoryContract {
    @Override
    protected MatchRepository matches() { return new InMemoryMatchRepository(); }
}
