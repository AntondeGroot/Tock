import { describe, expect, it } from 'vitest';
import { DEFAULT_LAYOUT } from 'ng-card-table';
import { tableLayout } from './table-layout';

/** A hand card's width, as a share of the board's width. */
const CARD_WIDTH = 100 / 6;

describe('tableLayout', () => {
  // A large layout has track in its middle and is taller than wide (here 1.4 times), so the pile
  // can't lie in the middle as on the cross. The hand lies in a row below the board, and the pile
  // and deck lie at the start of that same row — the pile's cards scattered a little round the
  // deck's spot, as the library does — with every hand card right of them, within the board's
  // width, and no two hand cards over each other. The usual board keeps the library's own layout.
  it('lays the hand under a large layout, right of the pile and deck', () => {
    const layout = tableLayout(() => 1.4);
    const hand = [0, 1, 2, 3, 4].map((i) => layout.hand(i, 5));
    const pile = layout.pile(0, 1);
    const deck = layout.deck(0, 1);

    // As on the cross (row 116 under a square board), 16% of the width below the board's bottom.
    const row = 140 + 16;
    for (const card of [...hand, deck]) expect(card.y).toBeCloseTo(row);
    expect(Math.hypot(pile.x - deck.x, pile.y - deck.y)).toBeLessThan(2);
    expect(hand[0].x - CARD_WIDTH / 2).toBeGreaterThan(pile.x + (CARD_WIDTH * pile.scale!) / 2);
    expect(hand[4].x + CARD_WIDTH / 2).toBeLessThanOrEqual(100);
    hand
      .slice(1)
      .forEach((card, i) => expect(card.x - hand[i].x).toBeGreaterThanOrEqual(CARD_WIDTH));

    expect(tableLayout(() => undefined).hand(0, 5)).toEqual(DEFAULT_LAYOUT.hand(0, 5));
  });
});
