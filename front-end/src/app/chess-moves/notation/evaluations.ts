import { PositionEvaluation } from '../ports/games';

/** How an evaluation of a position is named and written. */
export const EVALUATIONS: readonly { evaluation: PositionEvaluation; name: string; sign: string }[] = [
  { evaluation: 'EQUAL', name: 'Égalité', sign: '=' },
  { evaluation: 'UNCLEAR', name: 'Position peu claire', sign: '∞' },
  { evaluation: 'WHITE_SLIGHTLY_BETTER', name: 'Avantage léger des blancs', sign: '⩲' },
  { evaluation: 'WHITE_CLEARLY_BETTER', name: 'Avantage net des blancs', sign: '±' },
  { evaluation: 'WHITE_WINNING', name: 'Avantage décisif des blancs', sign: '+−' },
  { evaluation: 'BLACK_SLIGHTLY_BETTER', name: 'Avantage léger des noirs', sign: '⩱' },
  { evaluation: 'BLACK_CLEARLY_BETTER', name: 'Avantage net des noirs', sign: '∓' },
  { evaluation: 'BLACK_WINNING', name: 'Avantage décisif des noirs', sign: '−+' },
];
