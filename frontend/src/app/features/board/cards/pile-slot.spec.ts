import { describe, expect, it } from 'vitest';
import { PileSlot } from './pile-slot';
import { pileSpot } from './table-layout';

const colorOf = (playerId: string) => `colour of ${playerId}`;

describe('PileSlot', () => {
  // The slot only exists on a large layout, where the pile lies left of the hand: on the cross the
  // pile lies in the middle as it always has, with no frame. On a large layout the slot sits on the
  // pile's spot, without a colour until someone plays — then in the colour of the player who did.
  it("frames a large layout's pile in the colour of whoever played last, and the cross not at all", () => {
    expect(new PileSlot(() => undefined, colorOf).slot()).toBeUndefined();

    const pile = new PileSlot(() => 1.4, colorOf);
    pile.react({ ann: 5, bob: 5 });
    expect(pile.slot()).toEqual({ ...pileSpot(1.4), color: undefined });

    pile.react({ ann: 5, bob: 4 });
    expect(pile.slot()).toEqual({ ...pileSpot(1.4), color: 'colour of bob' });
  });
});
