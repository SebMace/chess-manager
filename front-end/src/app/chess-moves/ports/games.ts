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

export type Promotion = 'NONE' | 'QUEEN' | 'ROOK' | 'BISHOP' | 'KNIGHT';

/** A move as the player makes it on the board. */
export interface BoardMove {
  from: string;
  to: string;
  promotion: Promotion;
}

/** What comes of a move made on the board: the game with it, or why it is not written down. */
export type Entry =
  | { kind: 'entered'; game: Game }
  | { kind: 'illegal-move' }
  | { kind: 'promotion-required' }
  | { kind: 'several-pieces' }
  | { kind: 'no-piece' };

/** Port: the games. */
export abstract class Games {
  abstract replay(pgn: string): Observable<Replay>;
  abstract enter(moves: string[], move: BoardMove): Observable<Entry>;
  /** Moves the only piece that can go to the square chosen. */
  abstract enterTo(moves: string[], to: string, promotion: Promotion): Observable<Entry>;
}
