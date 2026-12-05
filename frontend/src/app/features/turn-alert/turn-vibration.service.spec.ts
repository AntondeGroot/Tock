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
});
