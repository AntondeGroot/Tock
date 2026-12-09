import { describe, expect, it } from 'vitest';
import { DEFAULT_LAYOUT } from 'ng-card-table';
import { pileSpot, tableLayout } from './table-layout';

/** A compact card's width on a large layout, as a share of the board's width. */
const CARD_WIDTH = 12.5;

describe('tableLayout', () => {
  // A large layout has track in its middle and is taller than wide (here 1.4 times), so the pile
  // can't lie in the middle as on the cross. The hand lies in a row below the board, and the pile
  // and deck lie at the start of that same row — the pile's cards scattered a little round the
  // deck's spot, as the library does — with every hand card right of them, within the board's
  // width, and no two hand cards over each other. The usual board keeps the library's own layout.
  it('lays the hand under a large layout, right of the pile and deck', () => {
    const layout = tableLayout(() => ({ aspect: 1.4 }));
    const hand = [0, 1, 2, 3, 4].map((i) => layout.hand(i, 5));
    const pile = layout.pile(0, 1);
    const deck = layout.deck(0, 1);

    // 13% of the width below the board's bottom: half a compact card (8.7%), and above it room
    // for a selected card to rise without covering the bottom row of tiles.
    const row = 140 + 13;
    for (const card of [...hand, deck]) expect(card.y).toBeCloseTo(row);
    expect(Math.hypot(pile.x - deck.x, pile.y - deck.y)).toBeLessThan(2);
    expect(hand[0].x - CARD_WIDTH / 2).toBeGreaterThan(pile.x + (CARD_WIDTH * pile.scale!) / 2);
    expect(hand[4].x + CARD_WIDTH / 2).toBeLessThanOrEqual(100);
    hand
      .slice(1)
      .forEach((card, i) => expect(card.x - hand[i].x).toBeGreaterThanOrEqual(CARD_WIDTH));

    expect(tableLayout(() => undefined).hand(0, 5)).toEqual(DEFAULT_LAYOUT.hand(0, 5));
  });

  // The large round table keeps its middle free, as the cross does: there the pile and the deck
  // lie, the pile's cards scattered round the deck's spot and, there being room, as large as the
  // hand's — not at the smaller size they have beside the hand on a block layout. With nothing left of it in its row,
  // the hand spreads over the whole width, centred under the board.
  it("lays the pile in a large layout's free middle, and the hand across the whole row", () => {
    const middle = { x: 50, y: 55, room: 30 };
    const layout = tableLayout(() => ({ aspect: 1.1, middle }));
    const pile = layout.pile(0, 1);
    const deck = layout.deck(0, 1);

    expect([deck.x, deck.y]).toEqual([middle.x, middle.y]);
    expect(Math.hypot(pile.x - deck.x, pile.y - deck.y)).toBeLessThan(2);
    expect(pile.scale).toBe(1);
    expect(tableLayout(() => ({ aspect: 1.1 })).pile(0, 1).scale).toBeLessThan(1);
    expect(layout.hand(0, 5).y).toBeCloseTo(110 + 13);
    expect(layout.hand(0, 5).x - CARD_WIDTH / 2).toBeGreaterThanOrEqual(0);
    expect(layout.hand(4, 5).x + CARD_WIDTH / 2).toBeLessThanOrEqual(100);
    expect((layout.hand(0, 5).x + layout.hand(4, 5).x) / 2).toBeCloseTo(50);
  });

  // A small middle — 3 to 5 players, where the track's inner corners come close — cannot take a
  // full-size pile: its cards, and the frame round them, shrink just enough to stay clear of the
  // tiles. A frame per unit of scale is 20% of the board wide, so 16% of room takes 0.8.
  it('shrinks the pile in a small middle until its frame fits', () => {
    const layout = tableLayout(() => ({ aspect: 1.1, middle: { x: 50, y: 55, room: 16 } }));

    expect(layout.pile(0, 1).scale).toBeCloseTo(0.8);
    expect(pileSpot({ aspect: 1.1, middle: { x: 50, y: 55, room: 16 } }).scale).toBeCloseTo(0.8);
  });

  // On the large board the pile's cards lie slightly turned, each a little differently from the
  // one under it, so the earlier plays peek out from under the top card — never more than a few
  // degrees, so every card still reads. The cross keeps its pile square.
  it('turns each pile card a little differently on a large layout', () => {
    const tilts = [0, 1, 2, 3].map((i) => tableLayout(() => ({ aspect: 1.4 })).pile(i, 4).rot!);

    tilts.slice(1).forEach((tilt, i) => expect(tilt).not.toBe(tilts[i]));
    for (const tilt of tilts) expect(Math.abs(tilt)).toBeLessThanOrEqual(6);
    expect(tableLayout(() => undefined).pile(1, 4).rot).toBe(DEFAULT_LAYOUT.pile(1, 4).rot);
  });
});
