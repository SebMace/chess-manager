import { Component, input } from '@angular/core';
import { Location } from '@angular/common';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Observable, of, throwError } from 'rxjs';
import { ReplayGame } from './replay-game';
import { ChessBoard, Orientation } from '../board/chess-board';
import { GameResult, Games, Replay } from '../ports/games';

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
  result: 'UNKNOWN',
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

  it('offers to go back only after a move, and forward only before the last one', async () => {
    await replay();
    const offered = () => ['Début', 'Coup précédent', 'Coup suivant', 'Fin'].filter((name) => !button(name).disabled);

    expect(offered()).toEqual(['Coup suivant', 'Fin']);
    await press('Coup suivant');
    expect(offered()).toEqual(['Début', 'Coup précédent', 'Coup suivant', 'Fin']);
    await press('Fin');
    expect(offered()).toEqual(['Début', 'Coup précédent']);
  });

  it('writes the moves in French and jumps to the one chosen', async () => {
    await replay();

    await press('Cf6');

    expect(board()!.position()).toBe(AFTER_NF6);
    expect(page.textContent).toContain('Après 1... Cf6');
    expect(button('Cf6').getAttribute('aria-current')).toBe('step');
  });

  it.each<[GameResult, string]>([
    ['WHITE_WINS', '1-0 · Victoire des blancs'],
    ['BLACK_WINS', '0-1 · Victoire des noirs'],
    ['DRAW', '½-½ · Partie nulle'],
  ])('closes the moves with the final score of %s', async (result, score) => {
    answer = of<Replay>({ ...REPLAYED, result } as Replay);

    await replay();

    expect(page.querySelector('.moves li:last-child')!.textContent?.trim()).toBe(score);
  });

  it('closes the moves with no score when the result is unknown', async () => {
    await replay();

    expect(page.querySelectorAll('.moves li').length).toBe(2);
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

  const download = () => page.querySelector<HTMLAnchorElement>('a[download]');

  const NAMED = '[White "Alice Bernard"]\n[Black "Hugo Dubois"]\n\n1. Nf3 *';

  it.each([
    [NAMED, 'Alice_Bernard_B_Hugo_Dubois_N.pgn'],
    ['1. Nf3 *', 'Inconnu_B_Inconnu_N.pgn'],
  ])('offers to save the replayed game %s as %s', async (pgn, file) => {
    await replay(pgn);

    expect(download()!.textContent).toContain('Télécharger le PGN');
    expect(download()!.download).toBe(file);
    expect(decodeURIComponent(download()!.href.split(',')[1])).toBe(pgn);
    expect(page.querySelector('app-download-help')).not.toBeNull();
  });

  it('offers no file and no copy before a game is replayed', () => {
    expect(download()).toBeNull();
    expect(button('Copier le PGN')).toBeUndefined();
  });

  it.each([
    [() => Promise.resolve(), 'PGN copié dans le presse-papiers.'],
    [() => Promise.reject(new Error('denied')), "Le PGN n'a pas pu être copié. Réessayez."],
  ])('copies the replayed game to the clipboard and says how it went', async (answering, message) => {
    const writeText = vi.fn(answering);
    Object.defineProperty(navigator, 'clipboard', { value: { writeText }, configurable: true });
    await replay(NAMED);

    await press('Copier le PGN');
    await fixture.whenStable();

    expect(writeText).toHaveBeenCalledWith(NAMED);
    expect(page.textContent).toContain(message);
  });

  it('puts a small copy button on the PGN field', async () => {
    await replay();

    const copy = page.querySelector('.pgn-field button[aria-label="Copier le PGN"]');

    expect(copy?.textContent).toContain('Copier');
  });

  it('lets the player paste and replay a game', () => {
    expect(page.querySelector('label')!.textContent).toBe('Collez la partie (PGN)');
    expect(page.querySelector('textarea')!.readOnly).toBe(false);
    expect(button('Rejouer')).toBeDefined();
  });

  const openWith = async (pgn: string) => {
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({
      providers: [
        { provide: Games, useValue: { replay: (pgn: string) => (replayed.push(pgn), answer) } },
        { provide: Location, useValue: { getState: () => ({ pgn }) } },
      ],
    });
    TestBed.overrideComponent(ReplayGame, { remove: { imports: [ChessBoard] }, add: { imports: [DrawnBoard] } });
    fixture = TestBed.createComponent(ReplayGame);
    page = fixture.nativeElement;
    await fixture.whenStable();
  };

  const comesBefore = (first: string, then: string) =>
    !!(page.querySelector(first)!.compareDocumentPosition(page.querySelector(then)!) & Node.DOCUMENT_POSITION_FOLLOWING);

  it('keeps the PGN field above the game the player pastes', async () => {
    await replay();

    expect(comesBefore('textarea', '.game')).toBe(true);
  });

  it('shows the board of a consulted game before its PGN', async () => {
    await openWith('1. Nf3 *');

    expect(comesBefore('.game', 'textarea')).toBe(true);
  });

  it('replays at once the game it is opened with', async () => {
    await openWith('1. Nf3 *');

    expect(replayed).toEqual(['1. Nf3 *']);
    expect(page.querySelector('textarea')!.value).toBe('1. Nf3 *');
    expect(page.querySelector('textarea')!.readOnly).toBe(true);
    expect(page.querySelector('label')!.textContent).toBe('PGN');
    expect(button('Rejouer')).toBeUndefined();
    expect(board()!.position()).toBe(START);
  });
});
