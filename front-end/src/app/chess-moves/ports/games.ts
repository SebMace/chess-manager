import { Observable } from 'rxjs';

/** A move of a game, in algebraic notation, with the position (FEN) it leads to. */
export interface PlayedMove {
  san: string;
  position: string;
}

export interface Game {
  startingPosition: string;
  moves: PlayedMove[];
}

/** What comes of replaying a PGN: the game, or why it cannot be replayed. */
export type Replay =
  | { kind: 'replayed'; game: Game }
  | { kind: 'illegal-move'; move: string }
  | { kind: 'unreadable' };

/** Port: the games. */
export abstract class Games {
  abstract replay(pgn: string): Observable<Replay>;
}
