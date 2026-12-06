import { signal } from '@angular/core';
import { describe, expect, it, vi } from 'vitest';
import { TurnAlert } from './turn-alert';
import { TurnVibration } from './turn-vibration.service';

/** An alert over a board whose turn and animations the test switches. */
function setUp() {
  const myTurn = signal(false);
  const pawnsMoving = signal(false);
  const vibration = { yourTurn: vi.fn() } as unknown as TurnVibration;
  const alert = new TurnAlert(
    myTurn,
    { moving: pawnsMoving },
    { dealingNewRound: () => false },
    vibration,
  );
  return { myTurn, pawnsMoving, vibration, alert };
}

describe('TurnAlert', () => {
  // The buzz says "it's your turn now": once, as the turn becomes yours. The board reports the turn
  // on every update while it stays yours — one buzz per update would nag — and the next time the
  // turn comes round to you, it buzzes again.
  it('buzzes once as each of your turns starts, not while it stays yours', () => {
    const { myTurn, vibration, alert } = setUp();

    for (const yours of [false, true, true, true, false, false, true]) {
      myTurn.set(yours);
      alert.buzzWhenReady();
    }

    expect(vibration.yourTurn).toHaveBeenCalledTimes(2);
  });

  // The turn passes to you while the last move's pawns are still walking. Buzzing then sends you
  // to a board you cannot play on yet: wait until the pawns have stopped.
  it('waits for the pawns to stop before buzzing', () => {
    const { myTurn, pawnsMoving, vibration, alert } = setUp();
    myTurn.set(true);
    pawnsMoving.set(true);

    alert.buzzWhenReady();
    expect(vibration.yourTurn).not.toHaveBeenCalled();

    pawnsMoving.set(false);
    alert.buzzWhenReady();
    expect(vibration.yourTurn).toHaveBeenCalledOnce();
  });
});
