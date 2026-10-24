package competition.ports;

import competition.domain.ClubId;
import competition.domain.FfeId;
import competition.domain.Player;

import java.util.Optional;

public interface ClubPlayers {
    Optional<Player> playerOfClub(ClubId club, FfeId ffeId);
}
