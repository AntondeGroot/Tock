import { Injectable, computed, signal } from '@angular/core';
import { readCookie, writeCookie } from '../../cookies';

/**
 * The board a player can choose in Settings: today's board, or one of the two large boards — the
 * round table with its nests moved inside, or the block layouts that stretch it to the phone's
 * height.
 */
export type LargeBoardChoice = 'off' | 'round' | 'blocks';

/**
 * The choice as it is saved. '1' is the blocks: the large board was a single switch before the round
 * table came, and a player who switched it on then keeps the layouts they chose.
 */
const LARGE_BOARD_COOKIE = 'largeBoard';
const SAVED: Record<string, LargeBoardChoice> = { '1': 'blocks', round: 'round' };
const TO_SAVE: Record<LargeBoardChoice, string> = { off: '0', round: 'round', blocks: '1' };

/**
 * A link can open a game on a large board for that visit — the dev previews do, to show it — by
 * carrying `largeboard=1` (the blocks) or `largeboard=round`, beside the `sessionid` and `playerid`
 * it already has. It is not saved: the player's own choice in Settings stays as it was.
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
  readonly choice = signal<LargeBoardChoice>(
    SAVED[new URLSearchParams(location.search).get(LARGE_BOARD_PARAM) ?? ''] ??
      SAVED[readCookie(LARGE_BOARD_COOKIE) ?? ''] ??
      'off',
  );

  private readonly phone = signal(false);

  /** The large board drawn right now — chosen, and on a phone — or undefined for today's board. */
  readonly layout = computed(() => {
    const choice = this.choice();
    return choice !== 'off' && this.phone() ? choice : undefined;
  });

  /** Whether the board is drawn large right now: chosen, and on a phone. */
  readonly active = computed(() => this.layout() !== undefined);

  constructor() {
    const phoneQuery = window.matchMedia(PHONE_QUERY);
    this.phone.set(phoneQuery.matches);
    phoneQuery.addEventListener('change', (change) => this.phone.set(change.matches));
  }

  /** The player's own choice, remembered for the next game. */
  choose(choice: LargeBoardChoice): void {
    this.choice.set(choice);
    writeCookie(LARGE_BOARD_COOKIE, TO_SAVE[choice]);
  }
}
