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
});
