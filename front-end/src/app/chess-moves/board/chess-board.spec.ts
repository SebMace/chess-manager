import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ChessboardView } from 'cm-chessboard/src/view/ChessboardView.js';
import { Chessboard } from 'cm-chessboard/src/Chessboard.js';
import { ChessBoard } from './chess-board';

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
});
