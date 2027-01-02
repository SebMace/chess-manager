import { Component, input, output } from '@angular/core';
import { Location } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Router } from '@angular/router';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NEVER, Observable, Subject, of, throwError } from 'rxjs';
import { ReplayGame } from './replay-game';
import { ChessBoard, Orientation, SquaresMove } from '../board/chess-board';
import { BoardMove, Entry, Game, GameResult, Games, ProposedVariations, Replay } from '../ports/games';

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
    page.querySelector<HTMLTextAreaElement>('#pgn')!.value = pgn;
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
    expect(page.querySelector<HTMLTextAreaElement>('#pgn')!.readOnly).toBe(false);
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

  const AFTER_E4 = 'rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1';
  const AFTER_D5 = 'rnbqkbnr/ppp1pppp/8/3p4/8/5N2/PPPPPPPP/RNBQKB1R w KQkq d6 0 2';
  const AFTER_C4 = 'rnbqkbnr/ppp1pppp/8/3p4/2P5/5N2/PP1PPPPP/RNBQKB1R b KQkq c3 0 2';
  const NONE: ProposedVariations = { pgn: '1. Nf3 Nf6 *', variations: [] };
  const D5: ProposedVariations = {
    pgn: '1. Nf3 Nf6 (1... d5) *',
    variations: [{ insteadOf: 2, moves: [{ san: 'd5', position: AFTER_D5 }] }],
  };

  const D5_C4: ProposedVariations = {
    pgn: '1. Nf3 Nf6 (1... d5 2. c4) *',
    variations: [{ insteadOf: 2, moves: [{ san: 'd5', position: AFTER_D5 }, { san: 'c4', position: AFTER_C4 }] }],
  };

  /** A kept game consulted from the list, which comes with its identifier. */
  const consultKept = async (games: Partial<Games> = {}, result: 'WHITE_WINS' | 'UNKNOWN' = 'WHITE_WINS',
      router: Partial<Router> = {}) => {
    answer = of<Replay>({ ...REPLAYED, result } as Replay);
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({
      providers: [
        { provide: Games, useValue: { replay: () => answer, variationsOf: () => of(NONE), judgementsOf: () => of([]), evaluationsOf: () => of([]), commentsOf: () => of([]), ...games } },
        { provide: Location, useValue: { getState: () => ({ pgn: '1. Nf3 Nf6 *', id: 'GAME-1' }) } },
        { provide: Router, useValue: router },
      ],
    });
    TestBed.overrideComponent(ReplayGame, { remove: { imports: [ChessBoard] }, add: { imports: [DrawnBoard] } });
    fixture = TestBed.createComponent(ReplayGame);
    page = fixture.nativeElement;
    await fixture.whenStable();
  };

  const play = async (from: string, to: string) => {
    board()!.moved.emit({ from, to });
    await fixture.whenStable();
  };

  const question = () => page.querySelector('[role="alertdialog"]')?.textContent!.replace(/\s+/g, ' ').trim();

  const proposedLine = () => page.querySelector('.moves li.variation')?.textContent!.replace(/\s+/g, '');

  const current = () => page.querySelector('.moves [aria-current="step"]')?.textContent!.trim();

  const alerts = () => Array.from(page.querySelectorAll('[role="alert"]'), (alert) => alert.textContent!.trim());

  // The screen is read from the history of the browser, where another person may have left it.
  it('leaves a consulted game that is not one of the games of the player', async () => {
    const left: unknown[] = [];
    await consultKept({ variationsOf: () => throwError(() => new HttpErrorResponse({ status: 404 })) }, 'WHITE_WINS',
      { navigate: (...where: unknown[]) => (left.push(where), Promise.resolve(true)) });

    expect(left).toEqual([[['/games'], { replaceUrl: true }]]);
  });

  it('shows the lines proposed on a consulted game, with the PGN that keeps them', async () => {
    const asked: string[] = [];

    await consultKept({
      variationsOf: (id) => (asked.push(id), of({
        pgn: '1. Nf3 (1. e4) 1... Nf6 *',
        variations: [{ insteadOf: 1, moves: [{ san: 'e4', position: AFTER_E4 }] }],
      })),
    });

    expect(asked).toEqual(['GAME-1']);
    expect(proposedLine()).toBe('(1.e4)');
    expect(page.querySelector<HTMLTextAreaElement>('#pgn')!.value).toBe('1. Nf3 (1. e4) 1... Nf6 *');
  });

  it('goes along a proposed line with the arrows, then back to the game', async () => {
    await consultKept({
      variationsOf: () => of({
        pgn: '1. Nf3 Nf6 (1... d5 2. c4) *',
        variations: [{ insteadOf: 2, moves: [{ san: 'd5', position: AFTER_D5 }, { san: 'c4', position: AFTER_C4 }] }],
      }),
    });

    await press('d5');
    expect(board()!.position()).toBe(AFTER_D5);
    expect(current()).toBe('d5');
    expect(page.textContent).toContain('Variante : après 1... d5');
    await press('Coup suivant');
    expect(board()!.position()).toBe(AFTER_C4);
    expect(button('Coup suivant').disabled).toBe(true);
    await press('Coup précédent');
    await press('Coup précédent');
    expect(board()!.position()).toBe(AFTER_NF3);
    expect(current()).toBe('Cf3');
    await press('Coup suivant');
    expect(board()!.position()).toBe(AFTER_NF6);
    expect(board()!.movable()).toBe(false);
  });

  it('tells that the lines proposed cannot be read', async () => {
    await consultKept({ variationsOf: () => throwError(() => new Error('down')) });

    expect(alerts()).toContain('Les variantes n\'ont pas pu être lues. Réessayez.');
  });

  it.each<[string, Observable<ProposedVariations>]>([
    ['are still being read', NEVER],
    ['cannot be read', throwError(() => new Error('down'))],
  ])('takes no proposal while the lines already proposed %s', async (_, read) => {
    await consultKept({ variationsOf: () => read });

    await press('Cf3');

    expect(board()!.movable()).toBe(false);
    expect(page.textContent).not.toContain('introduire une variante');
  });

  const enteringD5 = () =>
    of({
      kind: 'entered' as const,
      game: { startingPosition: START, moves: [{ san: 'Nf3', position: AFTER_NF3 }, { san: 'd5', position: AFTER_D5 }] },
    });

  it('asks whether to introduce a variation when another move than the one of the game is played', async () => {
    const entered: [string[], BoardMove][] = [];
    const proposed: unknown[] = [];
    await consultKept({
      enter: (moves, move) => (entered.push([moves, move]), enteringD5()),
      propose: (...line) => (proposed.push(line), of({ kind: 'kept', pgn: D5.pgn })),
    });
    await press('Cf3');

    await play('d7', 'd5');

    expect(entered).toEqual([[['Nf3'], { from: 'd7', to: 'd5', promotion: 'NONE' }]]);
    expect(question()).toContain('Voulez-vous introduire une variante ?');
    expect(question()).toContain('1... d5 à la place de 1... Cf6');
    expect(question()).not.toContain('remplacera');
    expect(document.activeElement).toBe(page.querySelector('[role="alertdialog"]'));
    expect(board()!.position()).toBe(AFTER_D5);
    expect(board()!.movable()).toBe(false);
    expect(proposed).toEqual([]);
  });

  it('keeps the variation once the player agrees', async () => {
    const proposed: [string, number, string[]][] = [];
    await consultKept({
      enter: () => enteringD5(),
      propose: (id, insteadOf, moves) => (proposed.push([id, insteadOf, moves]), of({ kind: 'kept', pgn: D5.pgn })),
    });
    await press('Cf3');
    await play('d7', 'd5');

    await press('Oui');

    expect(proposed).toEqual([['GAME-1', 2, ['d5']]]);
    expect(question()).toBeUndefined();
    expect(board()!.position()).toBe(AFTER_D5);
    expect(board()!.movable()).toBe(true);
    expect(proposedLine()).toBe('(1...d5)');
    expect(current()).toBe('d5');
    expect(page.querySelector<HTMLTextAreaElement>('#pgn')!.value).toBe(D5.pgn);
    expect(document.activeElement).toBe(page.querySelector('.caption'));
  });

  it('puts the piece back when the player introduces no variation', async () => {
    const proposed: unknown[] = [];
    await consultKept({
      enter: () => enteringD5(), propose: (...line) => (proposed.push(line), of({ kind: 'kept', pgn: D5.pgn })),
    });
    await press('Cf3');
    await play('d7', 'd5');
    const redrawn = board()!.redraw();

    await press('Non');

    expect(question()).toBeUndefined();
    expect(board()!.position()).toBe(AFTER_NF3);
    expect(board()!.redraw()).toBeGreaterThan(redrawn);
    expect(board()!.movable()).toBe(true);
    expect(proposed).toEqual([]);
    expect(document.activeElement).toBe(page.querySelector('.caption'));
  });

  it('forgets the question once another move is shown', async () => {
    await consultKept({ enter: () => enteringD5() });
    await press('Cf3');
    await play('d7', 'd5');

    await press('Cf6');

    expect(question()).toBeUndefined();
    expect(board()!.position()).toBe(AFTER_NF6);
  });

  it('goes forward when the move of the game is played', async () => {
    await consultKept({
      enter: () => of({ kind: 'entered' as const, game: (REPLAYED as { game: Game }).game }),
    });
    await press('Cf3');

    await play('g8', 'f6');

    expect(question()).toBeUndefined();
    expect(current()).toBe('Cf6');
    expect(board()!.position()).toBe(AFTER_NF6);
  });

  it('enters the variation kept when its first move is played', async () => {
    const proposed: unknown[] = [];
    await consultKept({
      variationsOf: () => of(D5), enter: () => enteringD5(),
      propose: (...line) => (proposed.push(line), of({ kind: 'kept', pgn: D5.pgn })),
    });
    await press('Cf3');

    await play('d7', 'd5');

    expect(question()).toBeUndefined();
    expect(current()).toBe('d5');
    expect(proposed).toEqual([]);
  });

  it('warns that the new variation replaces the one kept', async () => {
    const proposed: string[][] = [];
    await consultKept({
      variationsOf: () => of({ ...D5, variations: [{ insteadOf: 2, moves: [{ san: 'c5', position: AFTER_C4, comment: 'Bien.' }] }] }),
      enter: () => enteringD5(),
      propose: (_, __, moves) => (proposed.push(moves), of({ kind: 'kept', pgn: D5.pgn })),
    });
    await press('Cf3');

    await play('d7', 'd5');
    expect(question()).toContain('Elle remplacera la variante 1... c5, avec ses commentaires et ses jugements.');
    await press('Oui');

    expect(proposed).toEqual([['d5']]);
    expect(proposedLine()).toBe('(1...d5)');
  });

  it.each<[string, string]>([
    ['the last move of the game', 'Cf6'],
    ['a move inside a variation', 'd5'],
  ])('takes no move on the board from %s', async (_, shown) => {
    await consultKept({ variationsOf: () => of(D5_C4) });

    await press(shown);

    expect(board()!.movable()).toBe(false);
  });

  it('invites to play another move only where the game goes on', async () => {
    await consultKept();
    expect(page.textContent).toContain('pour introduire une variante');

    await press('Cf6');

    expect(page.textContent).not.toContain('pour introduire une variante');
  });

  // The answer may bring another line, whose moves would take what is said of those shown.
  it('takes no annotation of a variation while it is being saved', async () => {
    const saved = new Subject<{ kind: 'kept'; pgn: string }>();
    await consultKept({ variationsOf: () => of(D5), propose: () => saved });
    await press('d5');
    expect(commentField()).not.toBeNull();

    await press('Annuler le dernier coup');

    expect(commentField()).toBeNull();
    expect(judgementField()).toBeNull();
  });

  it('tells how to go on with a variation from the middle of it', async () => {
    await consultKept({ variationsOf: () => of(D5_C4) });

    await press('d5');
    expect(page.textContent).toContain('Pour continuer cette variante, affichez son dernier coup.');
    await press('c4');

    expect(page.textContent).not.toContain('Pour continuer cette variante, affichez son dernier coup.');
    expect(board()!.movable()).toBe(true);
  });

  it('proposes nothing from a double-click', async () => {
    await consultKept();

    button('Cf6').dispatchEvent(new MouseEvent('dblclick', { bubbles: true }));
    await fixture.whenStable();

    expect(board()!.position()).toBe(START);
    expect(page.textContent).not.toContain('ouble-cliquez');
  });

  it('goes on with a proposed line from its last move, without asking again', async () => {
    const entered: string[][] = [];
    const proposed: string[][] = [];
    await consultKept({
      variationsOf: () => of(D5),
      enter: (moves) => (entered.push(moves), of({
        kind: 'entered' as const,
        game: {
          startingPosition: START,
          moves: [
            { san: 'Nf3', position: AFTER_NF3 }, { san: 'd5', position: AFTER_D5 }, { san: 'c4', position: AFTER_C4 },
          ],
        },
      })),
      propose: (_, __, moves) => (proposed.push(moves), of({ kind: 'kept', pgn: NONE.pgn })),
    });

    await press('d5');
    await play('c2', 'c4');

    expect(question()).toBeUndefined();
    expect(entered).toEqual([['Nf3', 'd5']]);
    expect(proposed).toEqual([['d5', 'c4']]);
  });

  it('takes back the last move of a proposed line, which goes away with its last move', async () => {
    const proposed: string[][] = [];
    await consultKept({
      variationsOf: () => of(D5),
      propose: (_, __, moves) => (proposed.push(moves), of({ kind: 'kept', pgn: NONE.pgn })),
    });
    await press('d5');

    await press('Annuler le dernier coup');

    expect(proposed).toEqual([[]]);
    expect(proposedLine()).toBeUndefined();
    expect(board()!.position()).toBe(AFTER_NF3);
    expect(board()!.movable()).toBe(true);
    expect(button('Annuler le dernier coup')).toBeUndefined();
  });

  it('tells that a proposed move is not kept when it cannot be saved', async () => {
    await consultKept({ enter: () => enteringD5(), propose: () => throwError(() => new Error('down')) });
    await press('Cf3');
    await play('d7', 'd5');

    await press('Oui');

    expect(board()!.position()).toBe(AFTER_NF3);
    expect(alerts()).toContain('La variante n\'a pas été enregistrée. Réessayez.');
    expect(proposedLine()).toBeUndefined();
  });

  it('asks which piece a pawn of a proposed line becomes', async () => {
    const asked: string[] = [];
    const proposed: string[][] = [];
    await consultKept({
      enterTo: (moves, square, promotion) =>
        (asked.push(`${moves.join(' ')} ${square} ${promotion}`),
        promotion === 'NONE' ? of({ kind: 'promotion-required' as const }) : enteringD5()),
      propose: (_, __, moves) => (proposed.push(moves), of({ kind: 'kept', pgn: D5.pgn })),
    });
    await press('Cf3');

    board()!.chosen.emit('d5');
    await fixture.whenStable();
    expect(board()!.movable()).toBe(false);
    await press('Cavalier');
    await press('Oui');

    expect(asked).toEqual(['Nf3 d5 NONE', 'Nf3 d5 KNIGHT']);
    expect(proposed).toEqual([['d5']]);
    expect(board()!.movable()).toBe(true);
  });

  it('tells that a move of a proposed line is illegal', async () => {
    await consultKept({ enter: () => of({ kind: 'illegal-move' }) });
    await press('Cf3');
    const redrawn = board()!.redraw();

    board()!.moved.emit({ from: 'd7', to: 'd4' });
    await fixture.whenStable();

    expect(alerts()).toContain('Ce coup est illégal.');
    expect(board()!.redraw()).toBeGreaterThan(redrawn);
    expect(proposedLine()).toBeUndefined();
  });

  it.each<[string, () => Promise<void>]>([
    ['back to the game', () => press('Revenir à la partie')],
    ['on to another move', () => press('Cf3')],
  ])('forgets a move answered after the player has gone %s', async (_, leave) => {
    const proposed: unknown[] = [];
    const late = new Subject<Entry>();
    await consultKept({
      variationsOf: () => of(D5),
      enter: () => late,
      propose: (...line) => (proposed.push(line), of({ kind: 'kept', pgn: D5.pgn })),
    });
    await press('d5');
    board()!.moved.emit({ from: 'c2', to: 'c4' });

    await leave();
    late.next({ kind: 'entered', game: { startingPosition: START, moves: [{ san: 'c4', position: AFTER_C4 }] } });
    await fixture.whenStable();

    expect(proposed).toEqual([]);
    expect(proposedLine()).toBe('(1...d5)');
  });

  const judgementField = () => page.querySelector<HTMLSelectElement>('select.judgement');

  const evaluationField = () => page.querySelector<HTMLSelectElement>('select.evaluation');

  const judge = async (judgement: string) => {
    judgementField()!.value = judgement;
    judgementField()!.dispatchEvent(new Event('change'));
    await fixture.whenStable();
  };

  const status = () => page.querySelector('app-move-annotation [role="status"]')!.textContent!.trim();

  it('lets the player judge the move on the board', async () => {
    const judged: unknown[] = [];
    await consultKept({
      judge: (id, move, judgement) => (judged.push([id, move, judgement]), of({ pgn: '1. Nf3 Nf6 $1 *' })),
    });

    await press('Cf6');
    expect(page.textContent).toContain('Votre avis sur 1... Cf6');
    expect(judgementField()!.closest('mat-form-field')!.textContent).toContain('Jugement du coup');
    await judge('GOOD');

    expect(judged).toEqual([['GAME-1', 2, 'GOOD']]);
    expect(current()).toBe('Cf6!');
    expect(button('Cf6!, bon coup')).toBeDefined();
    expect(judgementField()!.value).toBe('GOOD');
    expect(status()).toBe('Jugement enregistré.');
    expect(page.querySelector<HTMLTextAreaElement>('#pgn')!.value).toBe('1. Nf3 Nf6 $1 *');
  });

  it('shows the judgements given before on a consulted game', async () => {
    await consultKept({ judgementsOf: () => of([{ move: 1, judgement: 'VERY_BAD' as const }]) });

    await press('Cf3??, très mauvais coup');

    expect(judgementField()!.value).toBe('VERY_BAD');
  });

  it('offers the six judgements by their name before their sign', async () => {
    await consultKept();

    await press('Cf6');

    expect(Array.from(judgementField()!.options, (option) => option.textContent!.trim())).toEqual([
      'Aucun', 'Très bon coup (!!)', 'Bon coup (!)', 'Coup intéressant (!?)', 'Coup douteux (?!)',
      'Mauvais coup (?)', 'Très mauvais coup (??)',
    ]);
  });

  it('withdraws the judgement of a move', async () => {
    const judged: unknown[] = [];
    await consultKept({
      judgementsOf: () => of([{ move: 2, judgement: 'GOOD' as const }]),
      judge: (_, move, judgement) => (judged.push([move, judgement]), of({ pgn: '1. Nf3 Nf6 *' })),
    });
    await press('Cf6!, bon coup');

    await judge('');

    expect(judged).toEqual([[2, undefined]]);
    expect(current()).toBe('Cf6');
  });

  it('tells that a judgement is not kept, and shows the one that is', async () => {
    await consultKept({ judge: () => throwError(() => new Error('down')) });
    await press('Cf6');

    await judge('GOOD');

    expect(alerts()).toEqual(['Le jugement n\'a pas été enregistré. Réessayez.']);
    expect(judgementField()!.value).toBe('');
    expect(current()).toBe('Cf6');
  });

  it('keeps one judgement after the other', async () => {
    const first = new Subject<{ pgn: string }>();
    const judged: number[] = [];
    await consultKept({
      judge: (_, move) => (judged.push(move), move === 1 ? first : of({ pgn: '1. Nf3 $1 Nf6 $2 *' })),
    });
    await press('Cf3');
    await judge('GOOD');
    await press('Cf6');
    await judge('BAD');
    expect(judged).toEqual([1]);

    first.next({ pgn: '1. Nf3 $1 Nf6 *' });
    first.complete();
    await fixture.whenStable();

    expect(judged).toEqual([1, 2]);
    expect(current()).toBe('Cf6?');
  });

  it('asks for no judgement on the starting position', async () => {
    await consultKept();

    expect(judgementField()).toBeNull();
  });

  it('lets the player judge a move of a variation', async () => {
    const judged: unknown[] = [];
    await consultKept({
      variationsOf: () => of(D5),
      judgeInVariation: (id, move, judgement) => (judged.push([id, move, judgement]), of({ pgn: '1. Nf3 Nf6 (1... d5 $5) *' })),
    });

    await press('d5');
    expect(page.textContent).toContain('Votre avis sur 1... d5 (variante)');
    await judge('INTERESTING');

    expect(judged).toEqual([['GAME-1', { insteadOf: 2, step: 1 }, 'INTERESTING']]);
    expect(current()).toBe('d5!?');
    expect(button('d5!?, coup intéressant')).toBeDefined();
    expect(button('Cf6')).toBeDefined();
    expect(judgementField()!.value).toBe('INTERESTING');
    expect(status()).toBe('Jugement enregistré.');
    expect(page.querySelector<HTMLTextAreaElement>('#pgn')!.value).toBe('1. Nf3 Nf6 (1... d5 $5) *');
  });

  it.each<[string, Partial<Games>, 'WHITE_WINS' | 'UNKNOWN']>([
    ['on a game still being entered', {}, 'UNKNOWN'],
    ['before the judgements given are known', { judgementsOf: () => NEVER }, 'WHITE_WINS'],
  ])('asks for no judgement %s', async (_, games, result) => {
    await consultKept(games, result);

    await press('Cf6');

    expect(judgementField()).toBeNull();
  });

  it('tells that the judgements cannot be read', async () => {
    await consultKept({ judgementsOf: () => throwError(() => new Error('down')) });

    expect(alerts()).toContain('Les jugements n\'ont pas pu être lus. Réessayez.');
  });

  const evaluate = async (evaluation: string) => {
    evaluationField()!.value = evaluation;
    evaluationField()!.dispatchEvent(new Event('change'));
    await fixture.whenStable();
  };

  it('lets the player evaluate the position on the board', async () => {
    const evaluated: unknown[] = [];
    await consultKept({
      evaluate: (id, move, evaluation) => (evaluated.push([id, move, evaluation]), of({ pgn: '1. Nf3 Nf6 $14 *' })),
    });

    await press('Cf6');
    expect(evaluationField()!.closest('mat-form-field')!.textContent).toContain('Évaluation de la position');
    await evaluate('WHITE_SLIGHTLY_BETTER');

    expect(evaluated).toEqual([['GAME-1', 2, 'WHITE_SLIGHTLY_BETTER']]);
    expect(current()).toBe('Cf6 ⩲');
    expect(button('Cf6, avantage léger des blancs')).toBeDefined();
    expect(evaluationField()!.value).toBe('WHITE_SLIGHTLY_BETTER');
    expect(status()).toBe('Évaluation enregistrée.');
    expect(page.querySelector<HTMLTextAreaElement>('#pgn')!.value).toBe('1. Nf3 Nf6 $14 *');
  });

  it('offers the eight evaluations by their name before their sign', async () => {
    await consultKept();

    await press('Cf6');

    expect(Array.from(evaluationField()!.options, (option) => option.textContent!.trim())).toEqual([
      'Aucune', 'Égalité (=)', 'Position peu claire (∞)',
      'Avantage léger des blancs (⩲)', 'Avantage net des blancs (±)', 'Avantage décisif des blancs (+−)',
      'Avantage léger des noirs (⩱)', 'Avantage net des noirs (∓)', 'Avantage décisif des noirs (−+)',
    ]);
  });

  it('shows the evaluation of a position beside the judgement of its move', async () => {
    await consultKept({
      judgementsOf: () => of([{ move: 1, judgement: 'GOOD' as const }]),
      evaluationsOf: () => of([{ move: 1, evaluation: 'EQUAL' as const }]),
    });

    await press('Cf3!, bon coup, égalité');

    expect(current()).toBe('Cf3! =');
    expect(judgementField()!.value).toBe('GOOD');
    expect(evaluationField()!.value).toBe('EQUAL');
  });

  it('withdraws the evaluation of a position', async () => {
    const evaluated: unknown[] = [];
    await consultKept({
      evaluationsOf: () => of([{ move: 2, evaluation: 'UNCLEAR' as const }]),
      evaluate: (_, move, evaluation) => (evaluated.push([move, evaluation]), of({ pgn: '1. Nf3 Nf6 *' })),
    });
    await press('Cf6, position peu claire');

    await evaluate('');

    expect(evaluated).toEqual([[2, undefined]]);
    expect(current()).toBe('Cf6');
  });

  it('tells that an evaluation is not kept, and shows the one that is', async () => {
    await consultKept({ evaluate: () => throwError(() => new Error('down')) });
    await press('Cf6');

    await evaluate('EQUAL');

    expect(alerts()).toEqual(['L\'évaluation n\'a pas été enregistrée. Réessayez.']);
    expect(evaluationField()!.value).toBe('');
  });

  it('asks for no evaluation in a variation', async () => {
    await consultKept({ variationsOf: () => of(D5) });

    await press('d5');

    expect(judgementField()).not.toBeNull();
    expect(evaluationField()).toBeNull();
  });

  it('tells that the evaluations cannot be read, and asks for none', async () => {
    await consultKept({ evaluationsOf: () => throwError(() => new Error('down')) });
    await press('Cf6');

    expect(alerts()).toContain('Les évaluations n\'ont pas pu être lues. Réessayez.');
    expect(evaluationField()).toBeNull();
  });

  const commentField = () => page.querySelector<HTMLTextAreaElement>('app-move-annotation textarea');

  /** Writes a comment, then leaves the field. */
  const comment = async (written: string) => {
    commentField()!.value = written;
    commentField()!.dispatchEvent(new Event('change'));
    await fixture.whenStable();
  };

  const commentStatus = () => page.querySelector('app-move-annotation .comment-status')!.textContent!.trim();

  const keptAs = (pgn: string) => of({ kind: 'kept' as const, pgn });

  it('keeps the comment of the move on the board when the field is left', async () => {
    const commented: unknown[] = [];
    await consultKept({
      comment: (id, move, written) => (commented.push([id, move, written]), keptAs('1. Nf3 Nf6 {Bien.} *')),
    });

    await press('Cf6');
    expect(commentField()!.closest('mat-form-field')!.textContent).toContain('Commentaire');
    await comment('Bien.');

    expect(commented).toEqual([['GAME-1', 2, 'Bien.']]);
    expect(commentField()!.value).toBe('Bien.');
    expect(commentStatus()).toBe('Commentaire enregistré.');
    expect(page.querySelector<HTMLTextAreaElement>('#pgn')!.value).toBe('1. Nf3 Nf6 {Bien.} *');
  });

  it('shows on each move the comment made before on it', async () => {
    await consultKept({ commentsOf: () => of([{ move: 1, comment: 'Classique.' }]) });

    await press('Cf3');
    expect(commentField()!.value).toBe('Classique.');
    await press('Cf6');

    expect(commentField()!.value).toBe('');
  });

  it('raises the title of the field above a comment made before, so that both can be read', async () => {
    await consultKept({ commentsOf: () => of([{ move: 1, comment: 'Classique.' }]) });

    await press('Cf3');

    expect(commentField()!.closest('mat-form-field')!.querySelector('.mdc-floating-label--float-above')).not.toBeNull();
  });

  it('keeps on screen a comment that is not kept, and names its move', async () => {
    const answer = new Subject<never>();
    await consultKept({ comment: () => answer });
    await press('Cf3');
    await comment('Classique.');
    await press('Cf6');

    answer.error(new Error('down'));
    await fixture.whenStable();

    expect(alerts()).toEqual(['Le commentaire de 1. Cf3 n\'a pas été enregistré. Réessayez.']);
    await press('Cf3');
    expect(commentField()!.value).toBe('Classique.');
  });

  it('tells that a comment cannot hold a closing brace', async () => {
    await consultKept({ comment: () => of({ kind: 'unwritable' as const }) });
    await press('Cf6');

    await comment('Bien }');

    expect(alerts()).toEqual(['Un commentaire ne peut pas contenir « } ».']);
    expect(commentField()!.value).toBe('Bien }');
  });

  it('keeps a comment and a judgement one after the other, even once the screen is left', async () => {
    const first = new Subject<{ kind: 'kept'; pgn: string }>();
    const asked: string[] = [];
    await consultKept({
      comment: () => (asked.push('comment'), first),
      judge: () => (asked.push('judge'), of({ pgn: '*' })),
    });
    await press('Cf6');
    await comment('Bien.');
    await judge('GOOD');
    expect(asked).toEqual(['comment']);

    fixture.destroy();
    first.next({ kind: 'kept', pgn: '*' });
    first.complete();

    expect(asked).toEqual(['comment', 'judge']);
  });

  const ANNOTATED: ProposedVariations = {
    pgn: '1. Nf3 Nf6 (1... d5 $1 {Le centre.}) *',
    variations: [{ insteadOf: 2, moves: [{ san: 'd5', position: AFTER_D5, judgement: 'GOOD', comment: 'Le centre.' }] }],
  };

  it('shows what was said before about a move of a variation, and not on the move of the game', async () => {
    await consultKept({ variationsOf: () => of(ANNOTATED) });

    await press('d5!, bon coup');
    expect(judgementField()!.value).toBe('GOOD');
    expect(commentField()!.value).toBe('Le centre.');
    await press('Cf6');

    expect(judgementField()!.value).toBe('');
    expect(commentField()!.value).toBe('');
  });

  it('keeps the comment of a move of a variation', async () => {
    const commented: unknown[] = [];
    await consultKept({
      variationsOf: () => of(D5),
      commentInVariation: (id, move, written) => (commented.push([id, move, written]), keptAs('1. Nf3 Nf6 (1... d5 {Bien.}) *')),
    });
    await press('d5');

    await comment(' Bien. ');

    expect(commented).toEqual([['GAME-1', { insteadOf: 2, step: 1 }, ' Bien. ']]);
    expect(commentField()!.value).toBe('Bien.');
    expect(commentStatus()).toBe('Commentaire enregistré.');
    await press('Cf3');
    expect(commentField()!.value).toBe('');
  });

  it('keeps on screen a comment that is not kept on a move of a variation, and names its move', async () => {
    await consultKept({ variationsOf: () => of(D5), commentInVariation: () => throwError(() => new Error('down')) });
    await press('d5');

    await comment('Bien.');

    expect(alerts()).toEqual(['Le commentaire de 1... d5 (variante) n\'a pas été enregistré. Réessayez.']);
    await press('Cf3');
    expect(commentField()!.value).toBe('');
    await press('d5');
    expect(commentField()!.value).toBe('Bien.');
  });

  const enteringC4 = () => of({
    kind: 'entered' as const,
    game: {
      startingPosition: START,
      moves: [{ san: 'Nf3', position: AFTER_NF3 }, { san: 'd5', position: AFTER_D5 }, { san: 'c4', position: AFTER_C4 }],
    },
  });

  it('keeps what was said about a variation that goes on', async () => {
    await consultKept({ variationsOf: () => of(ANNOTATED), enter: enteringC4, propose: () => keptAs('*') });
    await press('d5!, bon coup');

    board()!.moved.emit({ from: 'c2', to: 'c4' });
    await fixture.whenStable();

    expect(proposedLine()).toBe('(1...d5!2.c4)');
    expect(judgementField()!.value).toBe('');
    await press('d5!, bon coup');
    expect(commentField()!.value).toBe('Le centre.');
  });

  it('forgets what was said about a move taken back from a variation', async () => {
    await consultKept({ variationsOf: () => of(ANNOTATED), enter: enteringD5, propose: () => keptAs('*') });
    await press('d5!, bon coup');
    await press('Annuler le dernier coup');

    await play('d7', 'd5');
    await press('Oui');

    expect(proposedLine()).toBe('(1...d5)');
    expect(commentField()!.value).toBe('');
  });

  it('forgets a comment that was not kept once its move is taken back from a variation', async () => {
    await consultKept({
      variationsOf: () => of(D5), enter: enteringD5, propose: () => keptAs('*'),
      commentInVariation: () => throwError(() => new Error('down')),
    });
    await press('d5');
    await comment('Bien.');
    await press('Annuler le dernier coup');

    await play('d7', 'd5');
    await press('Oui');

    expect(commentField()!.value).toBe('');
  });

  // Each one writes the whole game over: sent together, one of them would be lost.
  it('keeps a comment before the next move of the variation', async () => {
    const first = new Subject<{ kind: 'kept'; pgn: string }>();
    const asked: string[] = [];
    await consultKept({
      variationsOf: () => of(D5), enter: enteringC4,
      commentInVariation: () => (asked.push('comment'), first),
      propose: () => (asked.push('propose'), keptAs('*')),
    });
    await press('d5');
    await comment('Bien.');
    board()!.moved.emit({ from: 'c2', to: 'c4' });
    await fixture.whenStable();
    expect(asked).toEqual(['comment']);

    first.next({ kind: 'kept', pgn: '*' });
    first.complete();
    await fixture.whenStable();

    expect(asked).toEqual(['comment', 'propose']);
    expect(proposedLine()).toBe('(1...d52.c4)');
    await press('d5');
    expect(commentField()!.value).toBe('Bien.');
  });

  it('asks for no comment on a game still being entered', async () => {
    await consultKept({}, 'UNKNOWN');

    await press('Cf6');

    expect(commentField()).toBeNull();
  });

  it('tells that the comments cannot be read', async () => {
    await consultKept({ commentsOf: () => throwError(() => new Error('down')) });

    expect(alerts()).toContain('Les commentaires n\'ont pas pu être lus. Réessayez.');
  });

  it('asks to finish entering a game before proposing a line on it', async () => {
    await consultKept({}, 'UNKNOWN');

    await press('Cf3');

    expect(page.textContent).toContain('Terminez la saisie de la partie pour pouvoir ajouter des variantes.');
    expect(board()!.movable()).toBe(false);
    expect(page.textContent).not.toContain('introduire une variante');
  });

  it('goes back to the game from a proposed line', async () => {
    await consultKept({ variationsOf: () => of(D5) });
    await press('d5');

    await press('Revenir à la partie');

    expect(board()!.position()).toBe(AFTER_NF6);
    expect(board()!.movable()).toBe(false);
    expect(button('Revenir à la partie')).toBeUndefined();
  });

  /** The names written above and below the board, in the order of the page. */
  const aroundTheBoard = () => Array.from(page.querySelectorAll('.board .player, .board app-chess-board'),
    (element) => element.tagName === 'APP-CHESS-BOARD' ? 'board' : element.textContent!.trim());

  const BETWEEN = '[White "Martin"]\n[Black "Dupont"]\n\n1. Nf3 *';

  it('names each player on their side of the board, which follows the board turned around', async () => {
    await openWith(BETWEEN);
    expect(aroundTheBoard()).toEqual(['Dupont (noirs)', 'board', 'Martin (blancs)']);

    await press('Retourner');

    expect(aroundTheBoard()).toEqual(['Martin (blancs)', 'board', 'Dupont (noirs)']);
  });

  it('writes nothing on the side of a player the game does not name', async () => {
    await openWith('[White "?"]\n[Black "Dupont"]\n\n1. Nf3 *');

    expect(aroundTheBoard()).toEqual(['Dupont (noirs)', 'board']);
  });

  it('replays at once the game it is opened with', async () => {
    await openWith('1. Nf3 *');

    expect(replayed).toEqual(['1. Nf3 *']);
    expect(page.querySelector<HTMLTextAreaElement>('#pgn')!.value).toBe('1. Nf3 *');
    expect(page.querySelector<HTMLTextAreaElement>('#pgn')!.readOnly).toBe(true);
    expect(page.querySelector('label')!.textContent).toBe('PGN');
    expect(button('Rejouer')).toBeUndefined();
    expect(board()!.position()).toBe(START);
  });
});
