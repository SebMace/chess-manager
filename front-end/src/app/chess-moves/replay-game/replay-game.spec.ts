import { Component, input } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Observable, of, throwError } from 'rxjs';
import { ReplayGame } from './replay-game';
import { ChessBoard, Orientation } from '../board/chess-board';
import { Games, Replay } from '../ports/games';

/** Stands for the drawing of the board, which needs a real browser. */
@Component({ selector: 'app-chess-board', template: '' })
class DrawnBoard {
  readonly position = input.required<string>();
  readonly orientation = input<Orientation>('white');
}

const START = 'rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1';
const AFTER_NF3 = 'rnbqkbnr/pppppppp/8/8/8/5N2/PPPPPPPP/RNBQKB1R b KQkq - 1 1';
const AFTER_NF6 = 'rnbqkb1r/pppppppp/5n2/8/8/5N2/PPPPPPPP/RNBQKB1R w KQkq - 2 2';
const REPLAYED: Replay = {
  kind: 'replayed',
  game: {
    startingPosition: START,
    moves: [{ san: 'Nf3', position: AFTER_NF3 }, { san: 'Nf6', position: AFTER_NF6 }],
  },
};

describe('ReplayGame', () => {
  let fixture: ComponentFixture<ReplayGame>;
  let page: HTMLElement;
  let answer: Observable<Replay>;
  let replayed: string[];

  beforeEach(async () => {
    answer = of(REPLAYED);
    replayed = [];
    TestBed.configureTestingModule({
      providers: [{ provide: Games, useValue: { replay: (pgn: string) => (replayed.push(pgn), answer) } }],
    });
    TestBed.overrideComponent(ReplayGame, { remove: { imports: [ChessBoard] }, add: { imports: [DrawnBoard] } });
    fixture = TestBed.createComponent(ReplayGame);
    page = fixture.nativeElement;
    await fixture.whenStable();
  });

  const board = () => fixture.debugElement.query((element) => element.name === 'app-chess-board')
    ?.componentInstance as DrawnBoard | undefined;

  const button = (name: string) => Array.from(page.querySelectorAll('button'))
    .find((candidate) => (candidate.getAttribute('aria-label') ?? candidate.textContent?.trim()) === name)!;

  const press = async (name: string) => {
    button(name).click();
    await fixture.whenStable();
  };

  const replay = async (pgn = '1. Nf3 Nf6 *') => {
    page.querySelector('textarea')!.value = pgn;
    await press('Rejouer');
  };

  it('shows the starting position of the replayed game', async () => {
    await replay();

    expect(replayed).toEqual(['1. Nf3 Nf6 *']);
    expect(board()!.position()).toBe(START);
    expect(page.textContent).toContain('Position de départ');
  });

  it('goes forward and backward through the moves', async () => {
    await replay();

    await press('Coup suivant');
    expect(board()!.position()).toBe(AFTER_NF3);
    await press('Fin');
    expect(board()!.position()).toBe(AFTER_NF6);
    await press('Coup précédent');
    expect(board()!.position()).toBe(AFTER_NF3);
    await press('Début');
    await press('Coup précédent');
    expect(board()!.position()).toBe(START);
  });

  it('writes the moves in French and jumps to the one chosen', async () => {
    await replay();

    await press('Cf6');

    expect(board()!.position()).toBe(AFTER_NF6);
    expect(page.textContent).toContain('Après 1... Cf6');
    expect(button('Cf6').getAttribute('aria-pressed')).toBe('true');
  });

  it('turns the board around', async () => {
    await replay();

    await press('Retourner');

    expect(board()!.orientation()).toBe('black');
  });

  it('asks for a game when nothing was pasted', async () => {
    await replay('  ');

    expect(replayed).toEqual([]);
    expect(page.textContent).toContain('Collez une partie');
  });

  it.each<[string, Observable<Replay>, string]>([
    ['the illegal move', of<Replay>({ kind: 'illegal-move', move: '2. e5' }), 'Le coup 2. e5 est illégal.'],
    ['that the text is not a game', of<Replay>({ kind: 'unreadable' }), "Ce texte n'est pas lisible comme une partie."],
    ['that the replay failed', throwError(() => new Error('down')), "La partie n'a pas pu être rejouée. Réessayez."],
  ])('tells %s, without a board', async (_, refusal, message) => {
    await replay();
    answer = refusal;

    await replay();

    expect(page.textContent).toContain(message);
    expect(board()).toBeUndefined();
  });
});
