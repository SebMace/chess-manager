package acceptance.support;

import competition.domain.ClubId;
import competition.domain.FfeId;
import competition.domain.Player;
import competition.ports.ClubPlayers;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** The players that the clubs of one scenario have, with an FFE identifier that the scenario does not write. */
public class PlayersOfClubs implements ClubPlayers {
    private record Membership(ClubId club, Player player) {
    }

    private final List<Membership> memberships = new ArrayList<>();

    public void add(ClubId club, String name, int rating) {
        FfeId ffeId = new FfeId("DEMOJ%03d".formatted(memberships.size() + 1));
        memberships.add(new Membership(club, new Player(ffeId, name, Optional.of(rating))));
    }

    public FfeId ffeIdOf(ClubId club, String name) {
        return memberships.stream()
                .filter(membership -> membership.club().equals(club) && membership.player().name().equals(name))
                .map(membership -> membership.player().ffeId())
                .findFirst().orElseThrow();
    }

    @Override
    public Optional<Player> playerOfClub(ClubId club, FfeId ffeId) {
        return memberships.stream()
                .filter(membership -> membership.club().equals(club) && membership.player().ffeId().equals(ffeId))
                .map(Membership::player)
                .findFirst();
    }
}
