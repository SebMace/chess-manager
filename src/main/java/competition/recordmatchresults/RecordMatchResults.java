package competition.recordmatchresults;

import competition.domain.MatchId;
import competition.ports.ClubPlayers;
import competition.ports.MatchRepository;

import java.util.List;

public class RecordMatchResults {
    public RecordMatchResults(MatchRepository matches, ClubPlayers players) {
    }

    public void recordMatchResults(MatchId match, List<PlayedBoard> boards) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
