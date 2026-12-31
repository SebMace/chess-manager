/** cm-chessboard ships no types: only what the application uses is declared. */
declare module 'cm-chessboard/src/Chessboard.js' {
  export const COLOR: { white: 'w'; black: 'b' };
  export const INPUT_EVENT_TYPE: { validateMoveInput: string; moveInputStarted: string; movingOverSquare: string };

  /** A gesture of the player on the board: the answer says whether the board may go on with it. */
  export interface MoveInput {
    type: string;
    squareFrom: string;
    squareTo?: string;
  }

  export class Chessboard {
    enableMoveInput(player: (event: MoveInput) => boolean, color?: 'w' | 'b'): void;
    getPiece(square: string): string | undefined;
    disableMoveInput(): void;
    isMoveInputEnabled(): boolean;
    constructor(context: HTMLElement, props: { position: string; assetsUrl: string });
    setPosition(fen: string, animated?: boolean): Promise<void>;
    setOrientation(color: 'w' | 'b', animated?: boolean): Promise<void>;
    destroy(): void;
  }
}

/** Used by the specs only, to leave the drawing out. */
declare module 'cm-chessboard/src/view/ChessboardView.js' {
  export class ChessboardView {
    redrawPieces(): void;
    cacheSpriteToDiv(wrapperId: string, url: string): void;
  }
}
