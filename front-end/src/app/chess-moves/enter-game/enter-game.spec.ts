import { Location } from '@angular/common';
import { Component, Provider, input, output } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NEVER, Observable, Subject, of, throwError } from 'rxjs';
import { EnterGame } from './enter-game';
import { ChessBoard, Orientation, SquaresMove } from '../board/chess-board';
import { BoardMove, Entry, GameAlreadyOver, GameToKeep, Games, ProposedVariations, Replay } from '../ports/games';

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
  let replayed: Observable<Replay>;
  let asked: [string[], BoardMove][];
  let chosen: [string[], string, string][];
  let kept: GameToKeep[];
  let keeping: Observable<{ id: string; pgn: string }>;
  let keptAgain: [string, GameToKeep][];
  let stored: Observable<ProposedVariations>;
  let read: string[];
  let replayedPgns: string[];
  let replacedStates: [string, unknown][];

  const configure = (extra: Provider[] = []) => {
    TestBed.configureTestingModule({
      providers: [...extra, {
        provide: Games,
        useValue: {
          enter: (moves: string[], move: BoardMove) => (asked.push([moves, move]), answer),
          enterTo: (moves: string[], to: string, promotion: string) => (chosen.push([moves, to, promotion]), answer),
          keep: (game: GameToKeep) => (kept.push(game), keeping),
          keepAgain: (id: string, game: GameToKeep) => (keptAgain.push([id, game]), keeping),
          variationsOf: (id: string) => (read.push(id), stored),
          replay: (pgn: string) => (replayedPgns.push(pgn), replayed),
        },
      }],
    });
    TestBed.overrideComponent(EnterGame, { remove: { imports: [ChessBoard] }, add: { imports: [DrawnBoard] } });
  };

  beforeEach(async () => {
    asked = [];
    chosen = [];
    kept = [];
    keptAgain = [];
    read = [];
    replayedPgns = [];
    replacedStates = [];
    keeping = of({ id: 'g1', pgn: PGN });
    replayed = of<Replay>({ kind: 'replayed', game: { startingPosition: START, moves: [E4, E5] }, result: 'UNKNOWN' });
    configure();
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
      .find((candidate) => (candidate.getAttribute('aria-label') ?? candidate.textContent?.trim()) === name)!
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

  it('goes back to the starting position to start over, and accepts a new game', async () => {
    await enterTwoMoves();

    await press('Nouvelle partie');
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

  const D4 = { san: 'd4', position: 'rnbqkbnr/pppppppp/8/8/3P4/8/PPP1PPPP/RNBQKBNR b KQkq d3 0 1' };
  const listed = () => Array.from(page.querySelectorAll('.moves li'), (item) => item.textContent!.replace(/\s+/g, ' ').trim());

  it('goes back and forward through the moves entered', async () => {
    await enterTwoMoves();

    await press('Coup précédent');
    expect(board().position()).toBe(AFTER_E4);
    expect(page.textContent).toContain('Aux noirs de jouer');
    await press('Début');
    expect(board().position()).toBe(START);
    await press('Coup suivant');
    expect(board().position()).toBe(AFTER_E4);
    await press('Fin');
    expect(board().position()).toBe(AFTER_E5);
    expect(listed().length).toBe(2);
  });

  it('shows the position after the move clicked in the list', async () => {
    await enterTwoMoves();

    await press('e4');

    expect(board().position()).toBe(AFTER_E4);
    expect(page.querySelector('.moves [aria-current="step"]')!.textContent!.trim()).toBe('e4');
  });

  const question = () => page.querySelector('[role="alertdialog"]')?.textContent!.replace(/\s+/g, ' ');

  const doubleClick = async (name: string) => {
    Array.from(page.querySelectorAll('.moves button'))
      .find((candidate) => candidate.textContent!.trim() === name)!
      .dispatchEvent(new MouseEvent('dblclick', { bubbles: true }));
    await fixture.whenStable();
  };
  const NOT_WHILE_ENTERING = 'Les variantes s\'ajoutent à une partie terminée et conservée';

  it('tells that variations wait for the game to be kept, on a double-click on a move', async () => {
    await enterTwoMoves();

    await doubleClick('e4');

    expect(page.querySelector('[role="alert"]')!.textContent).toContain(NOT_WHILE_ENTERING);
  });

  it.each<[string, () => Promise<void>]>([
    ['the player walks through the game', () => press('Coup précédent')],
    ['another move is played', () => move('g1', 'f3', entered(E4, E5, D4))],
  ])('takes the message about variations away once %s', async (_, act) => {
    await enterTwoMoves();
    await doubleClick('e4');

    await act();

    expect(page.textContent).not.toContain(NOT_WHILE_ENTERING);
  });

  it('warns before another move replaces what followed', async () => {
    await enterTwoMoves();
    await press('Début');
    const drawn = board().redraw();

    await move('d2', 'd4', entered(D4));

    expect(question()).toContain('Remplacer les coups suivants ?');
    expect(question()).toContain('Les variantes se feront une fois la partie terminée.');
    expect(listed()).toEqual(['1.e4', '1...e5']);
    expect(board().position()).toBe(START);
    expect(board().movable()).toBe(false);
    expect(board().redraw()).toBeGreaterThan(drawn);
  });

  it('keeps the game as it was when the replacement is given up', async () => {
    await enterTwoMoves();
    await press('Début');
    await move('d2', 'd4', entered(D4));

    await press('Annuler');

    expect(question()).toBeUndefined();
    expect(listed()).toEqual(['1.e4', '1...e5']);
    expect(board().movable()).toBe(true);
  });

  it('forgets the replacement asked when the player walks through the game', async () => {
    await enterTwoMoves();
    await press('Début');
    await move('d2', 'd4', entered(D4));

    await press('Coup suivant');

    expect(question()).toBeUndefined();
    expect(listed()).toEqual(['1.e4', '1...e5']);
  });

  it('replaces what followed with another move played from an earlier position', async () => {
    await enterTwoMoves();
    await press('Début');
    await move('d2', 'd4', entered(D4));

    await press('Remplacer');

    expect(asked.at(-1)![0]).toEqual([]);
    expect(board().position()).toBe(D4.position);
    expect(listed()).toEqual(['1.d4']);
  });

  it('keeps what followed when the next move is played again', async () => {
    await enterTwoMoves();
    await press('Début');

    await move('e2', 'e4', entered(E4));

    expect(board().position()).toBe(AFTER_E4);
    await press('Coup suivant');
    expect(board().position()).toBe(AFTER_E5);
  });

  it('keeps the whole game while an earlier move is shown', async () => {
    await enterTwoMoves();
    await press('Fin de partie');
    await press('Début');
    const result = page.querySelector('select')!;
    result.value = 'DRAW';
    result.dispatchEvent(new Event('change'));
    await fixture.whenStable();

    await press('Conserver la partie');

    expect(kept[0].moves).toEqual(['e4', 'e5']);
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
    const named = Array.from(page.querySelectorAll('label'))
      .find((candidate) => candidate.textContent?.trim().startsWith(label))!;
    const field = page.querySelector<HTMLInputElement | HTMLSelectElement>(`#${named.htmlFor}`)!;
    field.value = value;
    field.dispatchEvent(new Event(field instanceof HTMLSelectElement ? 'change' : 'input'));
    await fixture.whenStable();
  };

  const button = (name: string) => Array.from(page.querySelectorAll('button'))
    .find((candidate) => candidate.textContent?.trim() === name);

  const endGame = () => press('Fin de partie');

  const keepGame = async () => {
    if (button('Fin de partie')) await endGame();
    await type('Résultat', 'WHITE_WINS');
    await press('Conserver la partie');
  };

  const keepButton = () => Array.from(page.querySelectorAll('button'))
    .find((candidate) => candidate.textContent?.trim() === 'Conserver la partie');

  it('asks for the players and the result only once the game is over', async () => {
    expect(button('Fin de partie')).toBeUndefined();

    await move('e2', 'e4', entered(E4));
    expect(page.querySelector('select')).toBeNull();
    await endGame();

    expect(page.querySelector('select')).not.toBeNull();
    expect(page.textContent).toContain('Partie terminée.');
    expect(board().movable()).toBe(false);
    expect(button('Fin de partie')).toBeUndefined();
  });

  const takeBack = () => press('Annuler le dernier coup');

  it('takes back the last move played, and enters the next one in its place', async () => {
    await enterTwoMoves();

    await takeBack();

    expect(board().position()).toBe(AFTER_E4);
    expect(listed()).toEqual(['1.e4']);
    await move('d7', 'd5', entered(E4, D4));
    expect(asked.at(-1)![0]).toEqual(['e4']);
  });

  it('has no move to take back before the first one', () => {
    expect(button('Annuler le dernier coup')).toBeUndefined();
  });

  it('reopens a game ended when its last move is taken back', async () => {
    await enterTwoMoves();
    await endGame();

    await takeBack();

    expect(page.querySelector('select')).toBeNull();
    expect(board().movable()).toBe(true);
  });

  it('asks before erasing the moves that follow the one on the board', async () => {
    await enterTwoMoves();
    await press('Coup précédent');

    await press('Effacer les coups suivants');

    expect(question()).toContain('Effacer les coups suivants ?');
    expect(listed()).toEqual(['1.e4', '1...e5']);
  });

  const askToErase = async () => {
    await press('Coup précédent');
    await press('Effacer les coups suivants');
  };

  it('erases the moves that follow once confirmed, and goes on from the move on the board', async () => {
    await enterTwoMoves();
    await askToErase();

    await press('Effacer');

    expect(question()).toBeUndefined();
    expect(board().position()).toBe(AFTER_E4);
    expect(listed()).toEqual(['1.e4']);
    expect(document.activeElement).toBe(button('Annuler le dernier coup'));
    await move('d7', 'd5', entered(E4, D4));
    expect(asked.at(-1)![0]).toEqual(['e4']);
  });

  it('erases nothing when the player gives up', async () => {
    await enterTwoMoves();
    await askToErase();
    expect(board().movable()).toBe(false);

    await press('Annuler');

    expect(question()).toBeUndefined();
    expect(listed()).toEqual(['1.e4', '1...e5']);
    expect(board().movable()).toBe(true);
    expect(document.activeElement).toBe(button('Effacer les coups suivants'));
  });

  it('forgets the erasure asked when the player walks through the game', async () => {
    await enterTwoMoves();
    await askToErase();

    await press('Coup suivant');

    expect(question()).toBeUndefined();
    expect(listed()).toEqual(['1.e4', '1...e5']);
  });

  it('erases every move from the starting position, and keeps the names of the players', async () => {
    await enterTwoMoves();
    await type('Blancs', 'Alice Bernard');
    await press('Début');
    await press('Effacer les coups suivants');

    await press('Effacer');

    expect(listed()).toEqual([]);
    expect(document.activeElement).toBe(button('Nouvelle partie'));
    await move('e2', 'e4', entered(E4));
    expect(page.querySelector<HTMLInputElement>('form input')!.value).toBe('Alice Bernard');
  });

  it('reopens a game ended when the moves that follow are erased', async () => {
    await enterTwoMoves();
    await endGame();
    await askToErase();

    await press('Effacer');

    expect(page.querySelector('select')).toBeNull();
    expect(board().movable()).toBe(true);
  });

  it('takes no move back from a game kept', async () => {
    await enterTwoMoves();
    await endGame();
    await type('Résultat', 'DRAW');
    await press('Conserver la partie');

    expect((button('Annuler le dernier coup') as HTMLButtonElement).disabled).toBe(true);
  });

  it('reopens a game over when an earlier move is replaced, and keeps the names of its players', async () => {
    await enterTwoMoves();
    await endGame();
    await type('Blancs', 'Alice Bernard');
    await type('Résultat', 'DRAW');

    await press('Coup précédent');
    expect(board().movable()).toBe(true);
    await move('d7', 'd5', entered(E4, D4));
    await press('Remplacer');

    expect(page.querySelector('select')).toBeNull();
    expect(listed()).toEqual(['1.e4', '1...d4']);
    await endGame();
    expect(page.querySelector<HTMLInputElement>('form input')!.value).toBe('Alice Bernard');
    expect(page.querySelector<HTMLSelectElement>('select')!.value).toBe('');
  });

  it('reopens a game ended by mistake when a move of it is played again', async () => {
    await enterTwoMoves();
    await endGame();

    await press('Coup précédent');
    await move('e7', 'e5', entered(E4, E5));

    expect(page.querySelector('select')).toBeNull();
    expect(board().movable()).toBe(true);
  });

  it('asks for the result of the game before keeping it', async () => {
    await move('e2', 'e4', entered(E4));
    await endGame();

    const choices = Array.from(page.querySelectorAll('option:not([disabled])'), (option) => option.textContent!.trim());
    expect(choices).toEqual(['1-0', '0-1', '½-½']);
    expect(keepButton()!.disabled).toBe(true);
    await type('Résultat', 'BLACK_WINS');
    expect(keepButton()!.disabled).toBe(false);
  });

  it('keeps the game with the names of its players and its result', async () => {
    await enterTwoMoves();
    await endGame();
    await type('Blancs', 'Alice Bernard');
    await type('Noirs', 'Hugo Dubois');
    await type('Résultat', 'DRAW');

    await press('Conserver la partie');

    expect(kept).toEqual([{ moves: ['e4', 'e5'], white: 'Alice Bernard', black: 'Hugo Dubois', result: 'DRAW' }]);
    expect(page.textContent).toContain('La partie a été conservée.');
  });

  const entryTools = () => [
    ...page.querySelectorAll<HTMLInputElement | HTMLSelectElement>('form input, form select'),
    ...Array.from(page.querySelectorAll('button'))
      .filter((button) => ['Conserver la partie'].includes(button.textContent!.trim())),
  ];

  it('freezes the entry of a game kept, which can still be turned around', async () => {
    await move('e2', 'e4', entered(E4));

    await keepGame();

    expect(board().movable()).toBe(false);
    expect(entryTools().map((tool) => tool.disabled)).toEqual([true, true, true, true]);
    await press('Retourner');
    expect(board().orientation()).toBe('black');
  });

  it('freezes the entry while the game is being kept', async () => {
    keeping = NEVER;
    await move('e2', 'e4', entered(E4));

    await keepGame();

    expect(board().movable()).toBe(false);
    expect(entryTools().every((tool) => tool.disabled)).toBe(true);
  });

  it('gives the entry back with a new game', async () => {
    await move('e2', 'e4', entered(E4));
    await keepGame();

    await press('Nouvelle partie');

    expect(board().position()).toBe(START);
    expect(board().movable()).toBe(true);
    expect(page.textContent).not.toContain('La partie a été conservée.');
    expect(page.querySelector('a[download]')).toBeNull();
    await move('e2', 'e4', entered(E4));
    expect(entryTools().some((tool) => tool.disabled)).toBe(false);
  });

  it('no longer asks for the piece of a promotion left pending in a game kept', async () => {
    await move('e2', 'e4', entered(E4));
    await move('b7', 'a8', of<Entry>({ kind: 'promotion-required' }));

    await keepGame();

    expect(page.textContent).not.toContain('Cavalier');
  });

  it('tells that the game could not be kept, and lets the player try again', async () => {
    keeping = throwError(() => new Error('down'));
    await move('e2', 'e4', entered(E4));

    await keepGame();

    expect(page.textContent).toContain("La partie n'a pas pu être conservée. Réessayez.");
    expect(keepButton()!.disabled).toBe(false);
  });

  it('forgets the players and the result of a game given up for a new one', async () => {
    await move('e2', 'e4', entered(E4));
    await endGame();
    await type('Blancs', 'Alice Bernard');

    await press('Nouvelle partie');
    await move('e2', 'e4', entered(E4));
    await endGame();
    expect(keepButton()!.disabled).toBe(true);
    await type('Résultat', 'DRAW');
    await press('Conserver la partie');

    expect(kept.at(-1)).toEqual({ moves: ['e4'], white: '', black: '', result: 'DRAW' });
  });

  const mateBy = (plies: number) =>
    entered(...Array.from({ length: plies - 1 }, () => E4), { san: 'Qh4#', position: AFTER_E5 });

  const result = () => page.querySelector<HTMLSelectElement>('select')!;

  it.each([
    [3, 'Échec et mat : les blancs gagnent.', 'WHITE_WINS'],
    [4, 'Échec et mat : les noirs gagnent.', 'BLACK_WINS'],
  ])('tells the winner of a game ended by checkmate at ply %i and gives its result', async (plies, told, won) => {
    await move('d8', 'h4', mateBy(plies));

    expect(page.textContent).toContain(told);
    expect(page.textContent).not.toContain('de jouer');
    expect(result().value).toBe(won);
    await press('Conserver la partie');
    expect(kept.at(-1)!.result).toBe(won);
  });

  it('blocks the board and the result after checkmate, but not the names', async () => {
    await move('d8', 'h4', mateBy(4));

    expect(board().movable()).toBe(false);
    expect(button('Fin de partie')).toBeUndefined();
    expect(result().disabled).toBe(true);
    expect(Array.from(page.querySelectorAll<HTMLInputElement>('form input'), (name) => name.disabled))
      .toEqual([false, false]);
    expect(keepButton()!.disabled).toBe(false);
  });

  it('lets a checkmate entered wrong be replaced from the move before', async () => {
    await move('d8', 'h4', mateBy(4));

    await press('Coup précédent');
    expect(board().movable()).toBe(true);
    await move('d8', 'e7', entered(E4, E4, E4, E5));
    await press('Remplacer');

    expect(page.querySelector('select')).toBeNull();
    expect(page.textContent).not.toContain('Échec et mat');
  });

  it('forgets the checkmate and its result with a new game', async () => {
    await move('d8', 'h4', mateBy(4));

    await press('Nouvelle partie');

    expect(board().movable()).toBe(true);
    expect(page.textContent).toContain('Aux blancs de jouer');
    await move('e2', 'e4', entered(E4));
    await endGame();
    expect(result().value).toBe('');
  });

  const download = () => page.querySelector<HTMLAnchorElement>('a[download]');

  it('lets the player download the PGN of the game kept', async () => {
    await move('e2', 'e4', entered(E4));
    expect(download()).toBeNull();

    await keepGame();

    expect(download()!.textContent).toContain('Télécharger le PGN');
    expect(page.querySelector('app-download-help')).not.toBeNull();
    expect(decodeURIComponent(download()!.getAttribute('href')!.split(',')[1])).toBe(PGN);
  });

  it.each([
    ['Alice Bernard', 'Hugo Dubois', 'Alice_Bernard_B_Hugo_Dubois_N.pgn'],
    ['  Gaëlle ', 'a/b:c', 'Gaëlle_B_a_b_c_N.pgn'],
    ['', '  ', 'Inconnu_B_Inconnu_N.pgn'],
  ])('names the PGN file after the players "%s" and "%s"', async (white, black, file) => {
    await move('e2', 'e4', entered(E4));
    await endGame();
    await type('Blancs', white);
    await type('Noirs', black);

    await keepGame();

    expect(download()!.getAttribute('download')).toBe(file);
  });

  it('saves provisionally a game still going on, with an unknown result', async () => {
    expect(button('Sauvegarde provisoire')).toBeUndefined();
    await enterTwoMoves();
    await type('Blancs', 'Alice Bernard');

    await press('Sauvegarde provisoire');

    expect(kept).toEqual([{ moves: ['e4', 'e5'], white: 'Alice Bernard', black: '', result: 'UNKNOWN' }]);
    expect(page.textContent).toContain('La partie est sauvegardée provisoirement.');
    expect(board().movable()).toBe(true);
  });

  it('keeps the same game again after a provisional save', async () => {
    await move('e2', 'e4', entered(E4));
    await press('Sauvegarde provisoire');

    await move('e7', 'e5', entered(E4, E5));
    expect(page.textContent).not.toContain('sauvegardée provisoirement');
    await keepGame();

    expect(kept.length).toBe(1);
    expect(keptAgain).toEqual([['g1', { moves: ['e4', 'e5'], white: '', black: '', result: 'WHITE_WINS' }]]);
    expect(page.textContent).toContain('La partie a été conservée.');
  });

  it('saves and ends the game only once the move being written down is there', async () => {
    await move('e2', 'e4', entered(E4));
    const late = new Subject<Entry>();
    await move('e7', 'e5', late);
    const offered = () => ['Sauvegarde provisoire', 'Fin de partie'].filter((name) => !button(name)!.disabled);
    expect(offered()).toEqual([]);

    late.next({ kind: 'entered', game: { startingPosition: START, moves: [E4, E5] } });
    await fixture.whenStable();

    expect(offered()).toEqual(['Sauvegarde provisoire', 'Fin de partie']);
  });

  it('forgets a move answered after a new game is started', async () => {
    const late = new Subject<Entry>();
    await move('e2', 'e4', late);

    await press('Nouvelle partie');
    late.next({ kind: 'entered', game: { startingPosition: START, moves: [E4] } });
    await fixture.whenStable();
    expect(board().position()).toBe(START);

    await move('e2', 'e4', entered(E4));
    expect(board().position()).toBe(AFTER_E4);
  });

  it('tells that a game finished elsewhere was not written over', async () => {
    await move('e2', 'e4', entered(E4));
    await press('Sauvegarde provisoire');
    await move('e7', 'e5', entered(E4, E5));
    keeping = throwError(() => new GameAlreadyOver());

    await press('Sauvegarde provisoire');

    expect(page.textContent).toContain('Cette partie est déjà terminée : elle n\'a pas été modifiée.');
    expect(page.textContent).not.toContain('Réessayez');
  });

  it('keeps a new game apart from the one saved before', async () => {
    await move('e2', 'e4', entered(E4));
    await press('Sauvegarde provisoire');

    await press('Nouvelle partie');
    await move('e2', 'e4', entered(E4));
    await press('Sauvegarde provisoire');

    expect(kept.length).toBe(2);
    expect(keptAgain).toEqual([]);
  });

  /** The names written above and below the board, in the order of the page. */
  const aroundTheBoard = () => Array.from(page.querySelectorAll('.board .player, .board app-chess-board'),
    (element) => element.tagName === 'APP-CHESS-BOARD' ? 'board' : element.textContent!.trim());

  it('names each player on their side of the board as soon as the name is given', async () => {
    await move('e2', 'e4', entered(E4));
    expect(aroundTheBoard()).toEqual(['board']);

    await type('Blancs', 'Alice Bernard');
    await type('Noirs', 'Hugo Dubois');
    expect(aroundTheBoard()).toEqual(['Hugo Dubois (noirs)', 'board', 'Alice Bernard (blancs)']);

    await press('Retourner');
    expect(aroundTheBoard()).toEqual(['Alice Bernard (blancs)', 'board', 'Hugo Dubois (noirs)']);
  });

  const UNFINISHED = '[White "Alice Bernard"]\n[Black "?"]\n[Result "*"]\n\n1. e4 e5 *\n';

  /** Opens the screen as « Reprendre » does, or as a reload of it: the browser kept what it was opened with. */
  const takeUp = async (state: object, read: Observable<ProposedVariations>) => {
    TestBed.resetTestingModule();
    stored = read;
    configure([{ provide: Location, useValue: {
      getState: () => state,
      path: () => '/games/enter',
      replaceState: (path: string, query: string, then: unknown) => replacedStates.push([path, then]),
    } }]);
    fixture = TestBed.createComponent(EnterGame);
    page = fixture.nativeElement;
    await fixture.whenStable();
  };

  it('takes up again a game saved provisionally, as it is kept now', async () => {
    await takeUp({ id: 'g7', pgn: 'PGN saved before the last moves' }, of({ pgn: UNFINISHED, variations: [] }));

    expect(read).toEqual(['g7']);
    expect(replayedPgns).toEqual([UNFINISHED]);
    expect(board().position()).toBe(AFTER_E5);
    expect(aroundTheBoard()).toEqual(['board', 'Alice Bernard (blancs)']);
    await press('Sauvegarde provisoire');

    expect(keptAgain).toEqual([['g7', { moves: ['e4', 'e5'], white: 'Alice Bernard', black: '', result: 'UNKNOWN' }]]);
  });

  it('does not take up a game finished since', async () => {
    replayed = of<Replay>({ kind: 'replayed', game: { startingPosition: START, moves: [E4] }, result: 'DRAW' });

    await takeUp({ id: 'g7' }, of({ pgn: 'PGN', variations: [] }));

    expect(page.textContent).toContain('Cette partie est déjà terminée : elle n\'a pas été modifiée.');
    expect(board().position()).toBe(START);
  });

  it('tells that the game cannot be taken up when it cannot be read', async () => {
    await takeUp({ id: 'g7' }, throwError(() => new Error('down')));

    expect(page.textContent).toContain('La partie n\'a pas pu être reprise.');
  });

  it('does not bring back the game taken up once a new one is started, even after a reload', async () => {
    await takeUp({ id: 'g7' }, of({ pgn: UNFINISHED, variations: [] }));

    await press('Nouvelle partie');

    expect(replacedStates).toEqual([['/games/enter', {}]]);
  });

  it('leaves a new game alone when the one being taken up arrives late', async () => {
    const late = new Subject<ProposedVariations>();
    await takeUp({ id: 'g7' }, late);

    await press('Nouvelle partie');
    late.next({ pgn: UNFINISHED, variations: [] });
    await fixture.whenStable();

    expect(board().position()).toBe(START);
    expect(board().movable()).toBe(true);
  });
});
