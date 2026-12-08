import { describe, expect, it } from 'vitest';
import { compactFace } from './compact-face';

describe('compactFace', () => {
  // The compact card shows what the card does, not its corner index: a card that moves a pawn its
  // number of steps — the Queen 12, which players who don't know the court cards can't tell from a
  // Q, and the Four −4, as it moves back — the Seven, which may be split over two pawns, as a 7
  // with two pawns, the Jack's swap as two arrows, the King as a star, and the Ace, which does
  // either what the King does or one step, as the star above a 1.
  it.each([
    [1, { kind: 'starOrOne' }],
    [4, { kind: 'number', text: '\u22124' }],
    [5, { kind: 'number', text: '5' }],
    [7, { kind: 'split' }],
    [10, { kind: 'number', text: '10' }],
    [11, { kind: 'swap' }],
    [12, { kind: 'number', text: '12' }],
    [13, { kind: 'star' }],
  ])('shows a card of value %i as %o', (value, face) => {
    expect(compactFace({ value })).toEqual(face);
  });
});
