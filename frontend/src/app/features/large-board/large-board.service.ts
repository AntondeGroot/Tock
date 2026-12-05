import { Injectable, computed, signal } from '@angular/core';
import { readCookie, writeCookie } from '../../cookies';

/** '1' when the player turned the large board on; absent or '0' keeps today's board. */
const LARGE_BOARD_COOKIE = 'largeBoard';

/**
 * A link can open a game on the large board for that visit — the dev previews do, to show it — by
 * carrying `largeboard=1`, beside the `sessionid` and `playerid` it already has. It is not saved:
 * the player's own choice in Settings stays as it was.
 */
const LARGE_BOARD_PARAM = 'largeboard';

/** The phone layout, matching the 699px breakpoint the board's SCSS uses. */
const PHONE_QUERY = '(max-width: 699px)';

/**
 * The "Large board" setting, for players with weaker eyes: a board that fills the phone, with
 * bigger tiles. Off by default — then the game keeps its usual look. The choice is remembered
 * everywhere, but it only takes effect on a phone: a wider screen already has room for the board.
 */
@Injectable({ providedIn: 'root' })
export class LargeBoard {
  /** The player's choice, as Settings shows it — or the link's, for this visit. */
  readonly enabled = signal(
    new URLSearchParams(location.search).get(LARGE_BOARD_PARAM) === '1' ||
      readCookie(LARGE_BOARD_COOKIE) === '1',
  );

  private readonly phone = signal(false);

  /** Whether the board is drawn large right now: chosen, and on a phone. */
  readonly active = computed(() => this.enabled() && this.phone());

  constructor() {
    const phoneQuery = window.matchMedia(PHONE_QUERY);
    this.phone.set(phoneQuery.matches);
    phoneQuery.addEventListener('change', (change) => this.phone.set(change.matches));
  }

  /** The player's own choice, remembered for the next game. */
  setEnabled(enabled: boolean): void {
    this.enabled.set(enabled);
    writeCookie(LARGE_BOARD_COOKIE, enabled ? '1' : '0');
  }
}
