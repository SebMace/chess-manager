package competition.recordmatchresults;

import competition.domain.FfeId;
import competition.domain.GameResult;

/** What the administrator reads on the sheet of a match for one board: who played for each team, and the result. */
public record PlayedBoard(int board, FfeId homePlayer, FfeId awayPlayer, GameResult result) {
}
