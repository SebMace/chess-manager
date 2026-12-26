/** The French initials of the pieces: Roi, Dame, Tour, Fou, Cavalier. */
const FRENCH_PIECES: Record<string, string> = { K: 'R', Q: 'D', R: 'T', B: 'F', N: 'C' };

export const inFrench = (san: string) => san.replace(/[KQRBN]/g, (piece) => FRENCH_PIECES[piece]);

/** The move as a score sheet numbers it from the position it was played from. */
export const numbered = (positionBefore: string, san: string) => {
  const [, side, , , , moveNumber] = positionBefore.split(' ');
  return `${moveNumber}${side === 'b' ? '...' : '.'} ${san}`;
};
