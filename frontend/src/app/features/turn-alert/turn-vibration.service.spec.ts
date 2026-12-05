import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { TurnVibration } from './turn-vibration.service';

describe('TurnVibration', () => {
  let vibrate: ReturnType<typeof vi.fn>;

  beforeEach(() => {
    // jsdom can't vibrate; a phone that can has navigator.vibrate.
    vibrate = vi.fn();
    Object.defineProperty(navigator, 'vibrate', { value: vibrate, configurable: true });
  });

  afterEach(() => {
    delete (navigator as { vibrate?: unknown }).vibrate;
    delete (navigator as { userActivation?: unknown }).userActivation;
    document.cookie = 'vibrateOnTurn=; path=/; max-age=0';
  });

  // A player who never opened Settings feels a short buzz as their turn starts. One who switched it
  // off feels nothing — and still nothing after a reload or in the next game, which start a fresh
  // app that must read the choice back.
  it('buzzes by default, and stays quiet once switched off, also after a reload', () => {
    const vibration = TestBed.inject(TurnVibration);
    vibration.yourTurn();
    expect(vibrate).toHaveBeenCalledExactlyOnceWith(150);

    vibration.setEnabled(false);
    TestBed.resetTestingModule();
    TestBed.inject(TurnVibration).yourTurn();

    expect(vibrate).toHaveBeenCalledOnce();
  });

  // A browser only lets a page vibrate once the player has tapped it; before that it refuses the
  // call and logs an error. A game opened on the player's own turn therefore doesn't try — the
  // buzz returns from the first turn after they have touched the page.
  it("doesn't try to buzz before the player has tapped the page", () => {
    const userActivation = { hasBeenActive: false };
    Object.defineProperty(navigator, 'userActivation', {
      value: userActivation,
      configurable: true,
    });
    const vibration = TestBed.inject(TurnVibration);

    vibration.yourTurn();
    expect(vibrate).not.toHaveBeenCalled();

    userActivation.hasBeenActive = true;
    vibration.yourTurn();
    expect(vibrate).toHaveBeenCalledOnce();
  });
});
