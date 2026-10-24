package competition.recordmatchresults;

import competition.domain.Match;
import competition.domain.MatchId;
import competition.ports.ClubPlayers;
import competition.ports.MatchRepository;

import java.util.List;

public class RecordMatchResults {
    private final MatchRepository matches;
    private final ClubPlayers players;

    public RecordMatchResults(MatchRepository matches, ClubPlayers players) {
        this.matches = matches;
        this.players = players;
    }

    public void recordMatchResults(MatchId matchId, List<PlayedBoard> boards) {
        Match match = matches.find(matchId).orElseThrow();
        for (PlayedBoard board : boards) {
            match.recordResult(board.board(),
                    players.playerOfClub(match.home().club(), board.homePlayer()).orElseThrow(),
                    players.playerOfClub(match.away().club(), board.awayPlayer()).orElseThrow(),
                    board.result());
        }
        matches.save(match);
    }
}
