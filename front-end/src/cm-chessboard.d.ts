/** cm-chessboard ships no types: only what the application uses is declared. */
declare module 'cm-chessboard/src/Chessboard.js' {
  export const COLOR: { white: 'w'; black: 'b' };
  export class Chessboard {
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
  }
}
