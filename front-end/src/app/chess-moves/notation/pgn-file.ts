/** A player's name as part of a file name, without the spaces and the characters a file name cannot hold. */
const inFileName = (name: string) => {
  const known = name.trim() === '?' ? '' : name.trim();
  return known.replace(/[\s\\/:*?"<>|]+/g, '_') || 'Inconnu';
};

/** The name of the PGN file the player downloads: white's name then B, black's name then N. */
export const pgnFileName = (white: string, black: string) => `${inFileName(white)}_B_${inFileName(black)}_N.pgn`;

/** The value of a tag of a PGN, empty when the PGN does not say it. */
export const tagOf = (pgn: string, name: string) =>
  new RegExp(`\\[${name} "((?:\\\\.|[^"\\\\])*)"\\]`).exec(pgn)?.[1].replace(/\\(.)/g, '$1') ?? '';

/** The name of the PGN file of a game, taken from the players its tags name. */
export const pgnFileNameOf = (pgn: string) => pgnFileName(tagOf(pgn, 'White'), tagOf(pgn, 'Black'));

/** The PGN as a file the browser saves where it saves its downloads. */
export const pgnFile = (pgn: string) => `data:application/x-chess-pgn;charset=utf-8,${encodeURIComponent(pgn)}`;
