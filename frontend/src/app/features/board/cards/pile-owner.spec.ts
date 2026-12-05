import { describe, expect, it } from 'vitest';
import { PileOwner } from './pile-owner';

describe('PileOwner', () => {
  // The server says which cards were played, not by whom, so the owner of the top card is read off
  // the card counts: whoever's hand shrank played it. Nobody is known from the first counts alone;
  // a team trade (one card out of each hand, one in) leaves the pile and its owner as they were;
  // and a new round, which deals fresh cards onto an empty pile, clears it.
  it('names the player whose hand shrank, keeps them through a trade, and forgets them on a deal', () => {
    const owner = new PileOwner();

    owner.react({ ann: 5, bob: 5, cas: 5 });
    expect(owner.playerId()).toBeUndefined();

    owner.react({ ann: 4, bob: 5, cas: 5 });
    expect(owner.playerId()).toBe('ann');

    owner.react({ ann: 4, bob: 4, cas: 5 });
    expect(owner.playerId()).toBe('bob');

    owner.react({ ann: 5, bob: 4, cas: 4 }); // ann and cas trade
    expect(owner.playerId()).toBe('bob');

    owner.react({ ann: 0, bob: 0, cas: 0 }); // the round is played out
    owner.react({ ann: 4, bob: 4, cas: 4 }); // and the next one dealt
    expect(owner.playerId()).toBeUndefined();
  });
});
