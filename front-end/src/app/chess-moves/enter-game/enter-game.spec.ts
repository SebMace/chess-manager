import { Component, input, output } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Observable, of, throwError } from 'rxjs';
import { EnterGame } from './enter-game';
import { ChessBoard, Orientation, SquaresMove } from '../board/chess-board';
import { BoardMove, Entry, GameToKeep, Games } from '../ports/games';

/** Stands for the drawing of the board, which needs a real browser. */
@Component({ selector: 'app-chess-board', template: '' })
class DrawnBoard {
  readonly position = input.required<string>();
  readonly orientation = input<Orientation>('white');
  readonly movable = input(false);
  readonly redraw = input(0);
  readonly moved = output<SquaresMove>();
  readonly chosen = output<string>();
}

const START = 'rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1';
const AFTER_E4 = 'rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1';
const AFTER_E5 = 'rnbqkbnr/pppp1ppp/8/4p3/4P3/8/PPPP1PPP/RNBQKBNR w KQkq e6 0 2';
const E4 = { san: 'e4', position: AFTER_E4 };
const E5 = { san: 'e5', position: AFTER_E5 };
const PGN = '[White "Gaëlle"]\n\n1. e4 *\n';
const entered = (...moves: (typeof E4)[]): Observable<Entry> =>
  of<Entry>({ kind: 'entered', game: { startingPosition: START, moves } });

describe('EnterGame', () => {
  let fixture: ComponentFixture<EnterGame>;
  let page: HTMLElement;
  let answer: Observable<Entry>;
  let asked: [string[], BoardMove][];
  let chosen: [string[], string, string][];
  let kept: GameToKeep[];
  let keeping: Observable<string>;

  beforeEach(async () => {
    asked = [];
    chosen = [];
    kept = [];
    keeping = of(PGN);
    TestBed.configureTestingModule({
      providers: [{
        provide: Games,
        useValue: {
          enter: (moves: string[], move: BoardMove) => (asked.push([moves, move]), answer),
          enterTo: (moves: string[], to: string, promotion: string) => (chosen.push([moves, to, promotion]), answer),
          keep: (game: GameToKeep) => (kept.push(game), keeping),
        },
      }],
    });
    TestBed.overrideComponent(EnterGame, { remove: { imports: [ChessBoard] }, add: { imports: [DrawnBoard] } });
    fixture = TestBed.createComponent(EnterGame);
    page = fixture.nativeElement;
    await fixture.whenStable();
  });

  const board = () => fixture.debugElement.query((element) => element.name === 'app-chess-board')
    .componentInstance as DrawnBoard;

  const move = async (from: string, to: string, then: Observable<Entry>) => {
    answer = then;
    board().moved.emit({ from, to });
    await fixture.whenStable();
  };

  const press = async (name: string) => {
    Array.from(page.querySelectorAll('button'))
      .find((candidate) => candidate.textContent?.trim() === name)!
      .click();
    await fixture.whenStable();
  };

  const enterTwoMoves = async () => {
    await move('e2', 'e4', entered(E4));
    await move('e7', 'e5', entered(E4, E5));
  };

  it('starts from the starting position, ready for a move', () => {
    expect(board().position()).toBe(START);
    expect(board().movable()).toBe(true);
    expect(page.textContent).toContain('Aux blancs de jouer');
  });

  it('writes down each move made on the board', async () => {
    await enterTwoMoves();

    expect(asked).toEqual([
      [[], { from: 'e2', to: 'e4', promotion: 'NONE' }],
      [['e4'], { from: 'e7', to: 'e5', promotion: 'NONE' }],
    ]);
    expect(board().position()).toBe(AFTER_E5);
    expect(page.querySelector('ol')!.textContent).toContain('e5');
  });

  it('takes back the last move only', async () => {
    await enterTwoMoves();

    await press('Annuler le dernier coup');

    expect(board().position()).toBe(AFTER_E4);
    expect(page.querySelector('ol')!.textContent).not.toContain('e5');
    expect(page.textContent).toContain('Aux noirs de jouer');
  });

  it('goes back to the starting position to start over, and accepts a new game', async () => {
    await enterTwoMoves();

    await press('Recommencer');
    expect(board().position()).toBe(START);
    expect(page.querySelectorAll('li').length).toBe(0);
    await move('e2', 'e4', entered(E4));

    expect(asked.at(-1)![0]).toEqual([]);
    expect(board().position()).toBe(AFTER_E4);
  });

  it.each<[string, Observable<Entry>, string]>([
    ['that the move is illegal', of<Entry>({ kind: 'illegal-move' }), 'Ce coup est illégal.'],
    ['that the move failed', throwError(() => new Error('down')), "Le coup n'a pas pu être joué. Réessayez."],
  ])('tells %s and keeps the game', async (_, refusal, message) => {
    await move('e2', 'e4', entered(E4));

    await move('e7', 'e4', refusal);

    expect(page.textContent).toContain(message);
    expect(board().position()).toBe(AFTER_E4);
  });

  it('asks which piece the pawn becomes, then plays the move with it', async () => {
    await move('b7', 'a8', of<Entry>({ kind: 'promotion-required' }));
    expect(board().movable()).toBe(false);

    answer = entered(E4);
    await press('Cavalier');

    expect(asked.at(-1)![1]).toEqual({ from: 'b7', to: 'a8', promotion: 'KNIGHT' });
    expect(board().movable()).toBe(true);
  });

  it('turns the board around', async () => {
    await press('Retourner');

    expect(board().orientation()).toBe('black');
  });

  const choose = async (square: string, then: Observable<Entry>) => {
    answer = then;
    board().chosen.emit(square);
    await fixture.whenStable();
  };

  it('writes down the move to the square chosen', async () => {
    await choose('e4', entered(E4));

    expect(chosen).toEqual([[[], 'e4', 'NONE']]);
    expect(board().position()).toBe(AFTER_E4);
  });

  it('asks for the piece when several reach the square, and says nothing when none does', async () => {
    await choose('c3', of<Entry>({ kind: 'several-pieces' }));
    expect(page.textContent).toContain('Plusieurs pièces peuvent aller sur cette case');

    await choose('e5', of<Entry>({ kind: 'no-piece' }));
    expect(page.querySelector('[role="alert"]')).toBeNull();
  });

  it('promotes the only pawn that reaches the square chosen', async () => {
    await choose('a8', of<Entry>({ kind: 'promotion-required' }));

    answer = entered(E4);
    await press('Dame');

    expect(chosen.at(-1)).toEqual([[], 'a8', 'QUEEN']);
  });

  it('has the board drawn again to put a refused piece back', async () => {
    const before = board().redraw();

    await move('e2', 'e5', of<Entry>({ kind: 'illegal-move' }));

    expect(board().redraw()).toBeGreaterThan(before);
  });

  const type = async (label: string, value: string) => {
    const field = Array.from(page.querySelectorAll('label'))
      .find((candidate) => candidate.textContent?.trim().startsWith(label))!
      .querySelector<HTMLInputElement | HTMLSelectElement>('input, select')!;
    field.value = value;
    field.dispatchEvent(new Event(field instanceof HTMLSelectElement ? 'change' : 'input'));
    await fixture.whenStable();
  };

  const keepButton = () => Array.from(page.querySelectorAll('button'))
    .find((candidate) => candidate.textContent?.trim() === 'Conserver la partie');

  it('offers to keep the game once a move is played', async () => {
    expect(keepButton()).toBeUndefined();

    await move('e2', 'e4', entered(E4));

    expect(keepButton()).toBeDefined();
  });

  it('keeps the game with the names of its players and its result', async () => {
    await enterTwoMoves();
    await type('Blancs', 'Alice Bernard');
    await type('Noirs', 'Hugo Dubois');
    await type('Résultat', 'DRAW');

    await press('Conserver la partie');

    expect(kept).toEqual([{ moves: ['e4', 'e5'], white: 'Alice Bernard', black: 'Hugo Dubois', result: 'DRAW' }]);
    expect(page.textContent).toContain('La partie a été conservée.');
  });

  it('does not keep the same game twice, but keeps it again once it changes', async () => {
    await move('e2', 'e4', entered(E4));
    await press('Conserver la partie');
    expect(keepButton()!.disabled).toBe(true);

    await move('e7', 'e5', entered(E4, E5));

    expect(keepButton()!.disabled).toBe(false);
    expect(page.textContent).not.toContain('La partie a été conservée.');
  });

  it('tells that the game could not be kept, and lets the player try again', async () => {
    keeping = throwError(() => new Error('down'));
    await move('e2', 'e4', entered(E4));

    await press('Conserver la partie');

    expect(page.textContent).toContain("La partie n'a pas pu être conservée. Réessayez.");
    expect(keepButton()!.disabled).toBe(false);
  });

  it('forgets the players and the result of a game started over', async () => {
    await move('e2', 'e4', entered(E4));
    await type('Blancs', 'Alice Bernard');

    await press('Recommencer');
    await move('e2', 'e4', entered(E4));
    await press('Conserver la partie');

    expect(kept.at(-1)).toEqual({ moves: ['e4'], white: '', black: '', result: 'UNKNOWN' });
  });

  const download = () => page.querySelector<HTMLAnchorElement>('a[download]');

  it('lets the player download the PGN of the game kept', async () => {
    await move('e2', 'e4', entered(E4));
    expect(download()).toBeNull();

    await press('Conserver la partie');

    expect(download()!.textContent).toContain('Télécharger le PGN');
    expect(page.querySelector('app-download-help')).not.toBeNull();
    expect(decodeURIComponent(download()!.getAttribute('href')!.split(',')[1])).toBe(PGN);
  });

  it('no longer offers the PGN once the game has changed', async () => {
    await move('e2', 'e4', entered(E4));
    await press('Conserver la partie');

    await move('e7', 'e5', entered(E4, E5));

    expect(download()).toBeNull();
  });

  it.each([
    ['Alice Bernard', 'Hugo Dubois', 'Alice_Bernard_B_Hugo_Dubois_N.pgn'],
    ['  Gaëlle ', 'a/b:c', 'Gaëlle_B_a_b_c_N.pgn'],
    ['', '  ', 'Inconnu_B_Inconnu_N.pgn'],
  ])('names the PGN file after the players "%s" and "%s"', async (white, black, file) => {
    await move('e2', 'e4', entered(E4));
    await type('Blancs', white);
    await type('Noirs', black);

    await press('Conserver la partie');

    expect(download()!.getAttribute('download')).toBe(file);
  });
});
