import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ChessboardView } from 'cm-chessboard/src/view/ChessboardView.js';
import { Chessboard, INPUT_EVENT_TYPE, MoveInput } from 'cm-chessboard/src/Chessboard.js';
import { ChessBoard, SquaresMove } from './chess-board';

const START = 'rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1';
const AFTER_NF3 = 'rnbqkbnr/pppppppp/8/8/8/5N2/PPPPPPPP/RNBQKB1R b KQkq - 1 1';

describe('ChessBoard', () => {
  let fixture: ComponentFixture<ChessBoard>;
  let turns: ReturnType<typeof vi.spyOn>;

  const show = async (input: 'position' | 'orientation', value: string) => {
    fixture.componentRef.setInput(input, value);
    await fixture.whenStable();
  };

  beforeEach(async () => {
    // jsdom draws nothing: the drawing is left out, and only what the component asks of the library is observed.
    vi.spyOn(ChessboardView.prototype, 'redrawPieces').mockImplementation(() => {});
    vi.spyOn(Chessboard.prototype, 'setPosition').mockResolvedValue();
    turns = vi.spyOn(Chessboard.prototype, 'setOrientation').mockResolvedValue();
    fixture = TestBed.createComponent(ChessBoard);
    await show('position', START);
    turns.mockClear();
  });

  afterEach(() => vi.restoreAllMocks());

  it('does not turn the board, which blinks, to show another position', async () => {
    await show('position', AFTER_NF3);

    expect(turns).not.toHaveBeenCalled();
  });

  it('turns the board when the other side comes to the bottom', async () => {
    await show('orientation', 'black');

    expect(turns).toHaveBeenCalledExactlyOnceWith('b', true);
  });

  it('tells the move the player makes, and leaves the piece where it was put', async () => {
    const enabling = vi.spyOn(Chessboard.prototype, 'enableMoveInput').mockImplementation(() => {});
    const moves: SquaresMove[] = [];
    fixture.componentInstance.moved.subscribe((move) => moves.push(move));

    fixture.componentRef.setInput('movable', true);
    await fixture.whenStable();
    const player = enabling.mock.calls[0][0];
    const accepted = player({ type: INPUT_EVENT_TYPE.validateMoveInput, squareFrom: 'e2', squareTo: 'e4' });

    expect(moves).toEqual([{ from: 'e2', to: 'e4' }]);
    expect(accepted).toBe(true);
  });

  it('lets the player pick a piece up', async () => {
    const enabling = vi.spyOn(Chessboard.prototype, 'enableMoveInput').mockImplementation(() => {});

    fixture.componentRef.setInput('movable', true);
    await fixture.whenStable();
    const player = enabling.mock.calls[0][0];

    expect(player({ type: INPUT_EVENT_TYPE.moveInputStarted, squareFrom: 'e2' })).toBe(true);
  });

  it('draws the position again when asked to, to put a piece back', async () => {
    const drawing = vi.mocked(Chessboard.prototype.setPosition);
    drawing.mockClear();

    fixture.componentRef.setInput('redraw', 1);
    await fixture.whenStable();

    expect(drawing).toHaveBeenCalledExactlyOnceWith(START, true);
  });

  describe('choosing a square', () => {
    let chosen: string[];
    let player: (event: MoveInput) => boolean;

    /** Stands for the square the library draws, which jsdom does not get. */
    const press = (square: string) => {
      const drawn = document.createElement('div');
      drawn.setAttribute('data-square', square);
      (fixture.nativeElement as HTMLElement).querySelector('div')!.appendChild(drawn);
      drawn.dispatchEvent(new Event('pointerdown', { bubbles: true }));
    };

    beforeEach(async () => {
      const enabling = vi.spyOn(Chessboard.prototype, 'enableMoveInput').mockImplementation(() => {});
      chosen = [];
      fixture.componentInstance.chosen.subscribe((square) => chosen.push(square));
      fixture.componentRef.setInput('movable', true);
      await fixture.whenStable();
      player = enabling.mock.calls[0][0];
    });

    it('tells the square pressed when it holds no piece of the side to move', () => {
      press('e4');
      press('e7');

      expect(chosen).toEqual(['e4', 'e7']);
    });

    it('says nothing for a piece of the side to move, which the player is picking up', () => {
      press('e2');

      expect(chosen).toEqual([]);
    });

    it('says nothing for the square a picked piece is being moved to', () => {
      player({ type: INPUT_EVENT_TYPE.moveInputStarted, squareFrom: 'e2' });

      press('e4');

      expect(chosen).toEqual([]);
    });
  });
});

describe('ChessBoard under a path', () => {
  afterEach(() => vi.restoreAllMocks());

  it('loads the pieces relative to where the application is served', async () => {
    vi.spyOn(ChessboardView.prototype, 'redrawPieces').mockImplementation(() => {});
    const loading = vi.spyOn(ChessboardView.prototype, 'cacheSpriteToDiv').mockImplementation(() => {});
    const fixture = TestBed.createComponent(ChessBoard);
    fixture.componentRef.setInput('position', START);

    await fixture.whenStable();

    expect(loading).toHaveBeenCalledExactlyOnceWith('cm-chessboard-sprite', 'chessboard/pieces/standard.svg');
  });
});
