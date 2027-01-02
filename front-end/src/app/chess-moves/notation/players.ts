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

/** What is told of one player: their names and rating, or that they are not to be named. */
export interface PlayerEntry {
  lastName: string;
  firstName: string;
  elo: string;
  unnamed: boolean;
}

export const NOT_TOLD: PlayerEntry = { lastName: '', firstName: '', elo: '', unnamed: false };

const UNNAMED = 'NN';

/** The name as a PGN writes it: last name, then first name. */
export const nameOf = ({ lastName, firstName, unnamed }: PlayerEntry) =>
  unnamed ? UNNAMED : [lastName, firstName].map((part) => part.trim()).filter(Boolean).join(', ');

export const ratingIsPossible = ({ elo, unnamed }: PlayerEntry) =>
  unnamed || !elo.trim() || /^[1-9][0-9]*$/.test(elo.trim());

/** The rating to keep: none when it is not told, nor for a player left unnamed. */
export const ratingOf = (player: PlayerEntry) =>
  player.unnamed || !player.elo.trim() ? undefined : Number(player.elo.trim());

/** Both names are asked for, unless the player is not to be named. */
export const isTold = (player: PlayerEntry) =>
  (player.unnamed || (!!player.lastName.trim() && !!player.firstName.trim())) && ratingIsPossible(player);

/** The player read back from the tags of a kept game. */
export const playerWritten = (name: string, elo: string): PlayerEntry => {
  if (name === UNNAMED) return { ...NOT_TOLD, unnamed: true };
  const [lastName, ...firstName] = (name === '?' ? '' : name).split(', ');
  return { lastName, firstName: firstName.join(', '), elo, unnamed: false };
};
