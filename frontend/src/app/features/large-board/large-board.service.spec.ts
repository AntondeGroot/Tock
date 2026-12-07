import { afterEach, describe, expect, it, onTestFinished, vi } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { LargeBoard } from './large-board.service';

/** The setting, on a screen that is, or is not, as narrow as a phone. */
function largeBoardOn(phone: boolean): LargeBoard {
  vi.spyOn(window, 'matchMedia').mockReturnValue({
    matches: phone,
    addEventListener: () => undefined,
  } as unknown as MediaQueryList);
  return TestBed.inject(LargeBoard);
}

describe('LargeBoard', () => {
  afterEach(() => {
    vi.restoreAllMocks();
    document.cookie = 'largeBoard=; path=/; max-age=0';
  });

  // A wider screen already has room for the board, so the large board only takes over on a phone.
  // The choice itself stays switched on, so the same player gets it back on their phone.
  it.each([
    ['draws the board large on a phone', true, true],
    ["keeps today's board on a wider screen", false, false],
  ])('when switched on, %s', (_outcome, phone, active) => {
    const largeBoard = largeBoardOn(phone);

    largeBoard.choose('blocks');

    expect(largeBoard.choice()).toBe('blocks');
    expect(largeBoard.active()).toBe(active);
  });

  // Most players see well and prefer the realistic board, so a player who never opened the
  // setting keeps it — on a phone too.
  it('is off for a player who never switched it on', () => {
    const largeBoard = largeBoardOn(true);

    expect(largeBoard.choice()).toBe('off');
    expect(largeBoard.active()).toBe(false);
  });

  // A player who needs the large board should not have to find the setting again every game: a
  // reload — or the next game — starts a fresh app, which must read the choice back.
  it('remembers being switched on after a reload', () => {
    largeBoardOn(true).choose('blocks');

    TestBed.resetTestingModule();
    const afterReload = largeBoardOn(true);

    expect(afterReload.choice()).toBe('blocks');
    expect(afterReload.active()).toBe(true);
  });

  // The dev previews open a game straight on the large board with `largeboard=1` in the link. That
  // holds for the visit only: it must not be saved as the player's choice, so the next game without
  // that link opens the way they set it themselves.
  it('turns on for a link that asks for it, without saving that as the choice', () => {
    history.replaceState(null, '', '/?sessionid=s1&playerid=p0&largeboard=1');
    onTestFinished(() => history.replaceState(null, '', '/'));

    const largeBoard = largeBoardOn(true);

    expect(largeBoard.active()).toBe(true);
    expect(document.cookie).not.toContain('largeBoard=');
  });
});
