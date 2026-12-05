import { describe, expect, it, vi } from 'vitest';
import { TurnStartBuzz } from './turn-start-buzz';
import { TurnVibration } from './turn-vibration.service';

describe('TurnStartBuzz', () => {
  // The buzz says "it's your turn now": once, as the turn becomes yours. The board reports the turn
  // on every update while it stays yours — one buzz per update would nag — and the next time the
  // turn comes round to you, it buzzes again.
  it('buzzes once as each of your turns starts, not while it stays yours', () => {
    const vibration = { yourTurn: vi.fn() } as unknown as TurnVibration;
    const buzz = new TurnStartBuzz(vibration);

    for (const yours of [false, true, true, true, false, false, true]) buzz.react(yours);

    expect(vibration.yourTurn).toHaveBeenCalledTimes(2);
  });
});
