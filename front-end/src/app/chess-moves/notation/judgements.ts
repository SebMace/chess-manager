import { MoveJudgement } from '../ports/games';

/** How a judgement of a move is named and written, from the best to the worst. */
export const JUDGEMENTS: readonly { judgement: MoveJudgement; name: string; sign: string }[] = [
  { judgement: 'VERY_GOOD', name: 'Très bon coup', sign: '!!' },
  { judgement: 'GOOD', name: 'Bon coup', sign: '!' },
  { judgement: 'INTERESTING', name: 'Coup intéressant', sign: '!?' },
  { judgement: 'DUBIOUS', name: 'Coup douteux', sign: '?!' },
  { judgement: 'BAD', name: 'Mauvais coup', sign: '?' },
  { judgement: 'VERY_BAD', name: 'Très mauvais coup', sign: '??' },
];
