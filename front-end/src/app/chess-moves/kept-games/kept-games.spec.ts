import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { Observable, of, throwError } from 'rxjs';
import { KeptGames } from './kept-games';
import { Games, KeptGame } from '../ports/games';

const ALICE: KeptGame = { id: 'a', white: 'Alice Bernard', black: 'Hugo Dubois', result: 'WHITE_WINS', pgn: 'PGN A' };
const UNNAMED: KeptGame = { id: 'b', white: '?', black: '?', result: 'UNKNOWN', pgn: 'PGN B' };

describe('KeptGames', () => {
  let fixture: ComponentFixture<KeptGames>;
  let page: HTMLElement;
  let listed: Observable<KeptGame[]>;
  let deleting: Observable<null>;
  let deleted: string[];

  beforeEach(() => {
    listed = of([ALICE, UNNAMED]);
    deleting = of(null);
    deleted = [];
  });

  const open = async () => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: Games, useValue: { kept: () => listed, delete: (id: string) => (deleted.push(id), deleting) } },
      ],
    });
    fixture = TestBed.createComponent(KeptGames);
    page = fixture.nativeElement;
    await fixture.whenStable();
  };

  const rows = () => Array.from(page.querySelectorAll('li'));

  const press = async (name: string, within: ParentNode = page) => {
    Array.from(within.querySelectorAll('button'))
      .find((candidate) => candidate.textContent?.trim() === name)!
      .click();
    await fixture.whenStable();
  };

  const confirmation = () => page.querySelector<HTMLElement>('[role="alertdialog"]');

  it('lists the games with their players and their result', async () => {
    await open();

    expect(rows()[0].textContent).toContain('Alice Bernard – Hugo Dubois');
    expect(rows()[0].textContent).toContain('1-0');
    expect(rows()[1].textContent).toContain('? – ?');
    expect(rows()[1].textContent).toContain('*');
  });

  it('tells that no game is kept', async () => {
    listed = of([]);

    await open();

    expect(page.textContent).toContain('Aucune partie enregistrée.');
  });

  it('tells that the games could not be read', async () => {
    listed = throwError(() => new Error('down'));

    await open();

    expect(page.textContent).toContain("Les parties n'ont pas pu être lues. Réessayez.");
  });

  it('opens a game in the viewer', async () => {
    await open();
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);

    await press('Consulter', rows()[0]);

    expect(navigate).toHaveBeenCalledWith(['/games/consult'], { state: { pgn: 'PGN A', id: 'a' } });
  });

  it('takes up again an unfinished game only', async () => {
    await open();
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    expect(rows()[0].textContent).not.toContain('Reprendre');

    await press('Reprendre', rows()[1]);

    expect(navigate).toHaveBeenCalledWith(['/games/enter'], { state: { id: 'b', pgn: 'PGN B', white: '?', black: '?' } });
  });

  it.each([
    [0, 'Alice Bernard – Hugo Dubois', 'Alice_Bernard_B_Hugo_Dubois_N.pgn'],
    [1, '? – ?', 'Inconnu_B_Inconnu_N.pgn'],
  ])('asks before deleting game %s, naming the file the player may have downloaded', async (row, players, file) => {
    await open();

    await press('Supprimer', rows()[row]);

    expect(confirmation()!.textContent).toContain(`Supprimer la partie ${players} ?`);
    expect(confirmation()!.textContent).toContain(file);
    expect(deleted).toEqual([]);
  });

  it('takes the player to the confirmation, which a long list would leave out of sight', async () => {
    await open();

    await press('Supprimer', rows()[0]);

    expect(document.activeElement).toBe(confirmation());
  });

  it('takes them there again when they then ask about another game', async () => {
    await open();
    await press('Supprimer', rows()[0]);
    const other = Array.from(rows()[1].querySelectorAll('button')).at(-1)!;

    other.focus();
    other.click();
    await fixture.whenStable();

    expect(document.activeElement).toBe(confirmation());
  });

  it('deletes the game once confirmed', async () => {
    await open();
    await press('Supprimer', rows()[0]);

    await press('Supprimer', confirmation()!);

    expect(deleted).toEqual(['a']);
    expect(rows().length).toBe(1);
    expect(confirmation()).toBeNull();
  });

  it('keeps the game when the player cancels', async () => {
    await open();
    await press('Supprimer', rows()[0]);

    await press('Annuler', confirmation()!);

    expect(deleted).toEqual([]);
    expect(rows().length).toBe(2);
    expect(confirmation()).toBeNull();
  });

  it('tells that the game could not be deleted', async () => {
    deleting = throwError(() => new Error('down'));
    await open();
    await press('Supprimer', rows()[0]);

    await press('Supprimer', confirmation()!);

    expect(page.textContent).toContain("La partie n'a pas pu être supprimée. Réessayez.");
    expect(rows().length).toBe(2);
  });
});
