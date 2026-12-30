import { Orientation } from '../board/chess-board';

/** A player's name with their side; nothing for a player who is not named. */
const written = (name: string, side: string) => {
  const known = name.trim();
  return known && known !== '?' ? `${known} (${side})` : '';
};

/** Each player sits on their side of the board, which may be turned around. */
export const playersAround = (white: string, black: string, orientation: Orientation) => {
  const whites = written(white, 'blancs');
  const blacks = written(black, 'noirs');
  return orientation === 'white' ? { above: blacks, below: whites } : { above: whites, below: blacks };
};
