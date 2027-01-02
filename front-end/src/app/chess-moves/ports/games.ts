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
  | { kind: 'replayed'; game: Game; result: GameResult }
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

export type GameResult = 'WHITE_WINS' | 'BLACK_WINS' | 'DRAW' | 'UNKNOWN';

/** A game entered, with what the player says of it; a name left blank is unknown. */
export interface GameToKeep {
  moves: readonly string[];
  white: string;
  black: string;
  result: GameResult;
  /** Left out when not told. */
  whiteElo?: number;
  blackElo?: number;
}

/** A game once kept: its identity and the PGN that was kept. */
export interface Kept {
  id: string;
  pgn: string;
}

/** A game found in the list of those kept, with the PGN that replays it. */
export interface KeptGame {
  id: string;
  white: string;
  black: string;
  result: GameResult;
  pgn: string;
}

/** A line proposed instead of a move of a game, that move named by its place among the half-moves, from 1. */
export interface Variation {
  insteadOf: number;
  moves: VariationMove[];
}

/** A move of a proposed line, with what the player says about it. */
export interface VariationMove extends PlayedMove {
  judgement?: MoveJudgement;
  comment?: string;
}

/** Names a move of a proposed line: the line stands in for the half-move `insteadOf`, and `step` counts its moves from 1. */
export interface VariationStep {
  insteadOf: number;
  step: number;
}

/** The lines proposed on a kept game, with the PGN that keeps them. */
export interface ProposedVariations {
  pgn: string;
  variations: Variation[];
}

/** How good a move was. */
export type MoveJudgement = 'VERY_GOOD' | 'GOOD' | 'INTERESTING' | 'DUBIOUS' | 'BAD' | 'VERY_BAD';

/** The judgement given on a move of a game, that move named by its place among the half-moves, from 1. */
export interface JudgedMove {
  move: number;
  judgement: MoveJudgement;
}

/** Who stands better in a position. */
export type PositionEvaluation =
  | 'EQUAL' | 'UNCLEAR'
  | 'WHITE_SLIGHTLY_BETTER' | 'WHITE_CLEARLY_BETTER' | 'WHITE_WINNING'
  | 'BLACK_SLIGHTLY_BETTER' | 'BLACK_CLEARLY_BETTER' | 'BLACK_WINNING';

/** The evaluation of a position of a game, named by the half-move that led to it, from 1. */
export interface EvaluatedPosition {
  move: number;
  evaluation: PositionEvaluation;
}

/** The comment made on a move of a game, that move named by its place among the half-moves, from 1. */
export interface CommentedMove {
  move: number;
  comment: string;
}

/** What comes of a comment: the PGN that now keeps the game, or why it is not written down. */
export type Commenting = { kind: 'kept'; pgn: string } | { kind: 'unwritable' };

/** What comes of a line proposed on a kept game: the PGN that now keeps it, or why it is not kept. */
export type Proposal = { kind: 'kept'; pgn: string } | { kind: 'same-as-played' };

/** Port: the games. */
export abstract class Games {
  abstract replay(pgn: string): Observable<Replay>;
  abstract enter(moves: string[], move: BoardMove): Observable<Entry>;
  /** Moves the only piece that can go to the square chosen. */
  abstract enterTo(moves: string[], to: string, promotion: Promotion): Observable<Entry>;
  abstract keep(game: GameToKeep): Observable<Kept>;
  /** Writes over a game already kept, which keeps its identity. */
  abstract keepAgain(id: string, game: GameToKeep): Observable<Kept>;
  abstract kept(): Observable<KeptGame[]>;
  abstract delete(id: string): Observable<null>;
  abstract variationsOf(id: string): Observable<ProposedVariations>;
  /** Keeps the line proposed instead of a move of a kept game; a line without a move withdraws it. */
  abstract propose(id: string, insteadOf: number, moves: string[]): Observable<Proposal>;
  abstract judgementsOf(id: string): Observable<JudgedMove[]>;
  /** Keeps the judgement of a move of a kept game, or withdraws it, and gives the PGN that now keeps the game. */
  abstract judge(id: string, move: number, judgement: MoveJudgement | undefined): Observable<{ pgn: string }>;
  /** The same, for a move of a line proposed on the game. */
  abstract judgeInVariation(id: string, move: VariationStep, judgement: MoveJudgement | undefined): Observable<{ pgn: string }>;
  abstract evaluationsOf(id: string): Observable<EvaluatedPosition[]>;
  /** Keeps the evaluation of the position a move led to, or withdraws it, and gives the PGN that now keeps the game. */
  abstract evaluate(id: string, move: number, evaluation: PositionEvaluation | undefined): Observable<{ pgn: string }>;
  abstract commentsOf(id: string): Observable<CommentedMove[]>;
  /** Keeps the comment of a move of a kept game; a blank one withdraws it. */
  abstract comment(id: string, move: number, comment: string): Observable<Commenting>;
  /** The same, for a move of a line proposed on the game. */
  abstract commentInVariation(id: string, move: VariationStep, comment: string): Observable<Commenting>;
}

/** The game to write over has a result: it is finished, and stays as it was kept. */
export class GameAlreadyOver extends Error {}

/** The players saved with a game are set for good. */
export class PlayersAlreadySet extends Error {}
