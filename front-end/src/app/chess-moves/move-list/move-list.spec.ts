import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MoveList, WrittenMove } from './move-list';

const MOVES: WrittenMove[] = ['e4', 'e5', 'Cf3', 'Cc6', 'Fb5', 'a6', 'Fa4', 'Cf6'].map((san, index) => ({
  number: `${Math.floor(index / 2) + 1}.`,
  san,
}));

describe('MoveList', () => {
  let fixture: ComponentFixture<MoveList>;
  let list: HTMLOListElement;

  const show = async (current: number) => {
    fixture.componentRef.setInput('current', current);
    await fixture.whenStable();
  };

  // No layout is computed outside a browser: each move is given a height of 40, in a list showing 100 of them.
  const layOut = () => {
    Object.defineProperty(list, 'clientHeight', { value: 100 });
    list.getBoundingClientRect = () => ({ top: 0, height: 100 }) as DOMRect;
    list.querySelectorAll('button').forEach((button, index) => {
      button.getBoundingClientRect = () => ({ top: index * 40 - list.scrollTop, height: 40 }) as DOMRect;
    });
  };

  beforeEach(async () => {
    fixture = TestBed.createComponent(MoveList);
    fixture.componentRef.setInput('moves', MOVES);
    await show(0);
    list = fixture.nativeElement.querySelector('ol');
    layOut();
  });

  it('keeps the current move in the middle of the list', async () => {
    await show(7);

    expect(list.scrollTop).toBe(210);
  });

  it('shows the beginning of the game again when the board is back to the starting position', async () => {
    await show(7);

    await show(0);

    expect(list.scrollTop).toBe(0);
  });

  it('stays still under a move chosen in the list, so that a double-click lands on it', async () => {
    await show(7);

    list.querySelectorAll('button')[7].click();
    await show(8);

    expect(list.scrollTop).toBe(210);
  });

  it('follows the game again once a move is chosen elsewhere', async () => {
    await show(7);
    list.querySelectorAll('button')[7].click();
    await show(8);

    await show(4);

    expect(list.scrollTop).toBe(90);
  });

  const withAProposedLine = async () => {
    fixture.componentRef.setInput('moves', [
      { number: '1.', san: 'e4' },
      { number: '1...', san: 'e5' },
      { number: '2.', san: 'Cf3', variation: [{ number: '2.', san: 'Fc4' }, { number: '', san: 'Cc6' }] },
      { number: '2...', san: 'Cc6' },
    ]);
    await fixture.whenStable();
  };

  const moveIn = (item: number, move = 0) => list.querySelectorAll(':scope > li')[item].querySelectorAll('button')[move];

  it('writes a proposed line in parentheses after the move it replaces', async () => {
    await withAProposedLine();

    const items = Array.from(list.querySelectorAll(':scope > li'));
    expect(items.map((item) => Array.from(item.querySelectorAll('button'), (button) => button.textContent!.trim())))
      .toEqual([['e4'], ['e5'], ['Cf3'], ['Fc4', 'Cc6'], ['Cc6']]);
    expect(items[3].textContent!.replace(/\s+/g, '')).toBe('(2.Fc4Cc6)');
  });

  it('shows the position of the move chosen in a proposed line', async () => {
    const chosen: unknown[] = [];
    fixture.componentInstance.goToVariation.subscribe((move) => chosen.push(move));
    await withAProposedLine();

    moveIn(3, 1).click();

    expect(chosen).toEqual([{ insteadOf: 3, step: 2 }]);
  });

  it('marks the move of a proposed line that is on the board', async () => {
    await withAProposedLine();

    fixture.componentRef.setInput('currentInVariation', { insteadOf: 3, step: 1 });
    await fixture.whenStable();

    expect(Array.from(list.querySelectorAll('[aria-current="step"]'), (button) => button.textContent!.trim()))
      .toEqual(['Fc4']);
  });

  it('asks to propose another move on a double-click on a move of the game', async () => {
    const varied: number[] = [];
    fixture.componentInstance.vary.subscribe((ply) => varied.push(ply));
    await withAProposedLine();

    moveIn(2).dispatchEvent(new MouseEvent('dblclick', { bubbles: true }));

    expect(varied).toEqual([3]);
  });
});
