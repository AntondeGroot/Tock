import { describe, expect, it } from 'vitest';
import { compactFace } from './compact-face';

/** The symbol as it is shown: as text, not as a colour emoji. */
const asText = (symbol: string) => symbol + '\uFE0E';

describe('compactFace', () => {
  // The compact card shows what the full card shows, only bigger: the rank as printed in its
  // corner (A, 2–10, J, Q, K) and the suit's symbol, red for hearts and diamonds. The suits come in
  // the order of the card sprite's rows: clubs, diamonds, hearts, spades.
  it.each([
    [
      { suit: 0, value: 1 },
      { rank: 'A', suit: asText('♣'), red: false },
    ],
    [
      { suit: 1, value: 10 },
      { rank: '10', suit: asText('♦'), red: true },
    ],
    [
      { suit: 2, value: 11 },
      { rank: 'J', suit: asText('♥'), red: true },
    ],
    [
      { suit: 3, value: 12 },
      { rank: 'Q', suit: asText('♠'), red: false },
    ],
    [
      { suit: 2, value: 13 },
      { rank: 'K', suit: asText('♥'), red: true },
    ],
  ])('shows %o as its rank and suit', (card, face) => {
    expect(compactFace(card)).toEqual(face);
  });
});
