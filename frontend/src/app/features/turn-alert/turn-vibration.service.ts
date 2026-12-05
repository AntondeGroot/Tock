import { Injectable, signal } from '@angular/core';
import { readCookie, writeCookie } from '../../cookies';

/** '0' when the player turned the vibration off; absent or '1' keeps it on. */
const VIBRATE_COOKIE = 'vibrateOnTurn';

/** Long enough to feel in a hand or a pocket, short enough not to startle. */
const BUZZ_MS = 150;

/**
 * A short buzz when the player's turn starts, so they notice it without watching the board. On by
 * default, and a switch in Settings. Only phones that let a web page vibrate feel it — Android,
 * not iPhone — elsewhere it does nothing.
 */
@Injectable({ providedIn: 'root' })
export class TurnVibration {
  readonly enabled = signal(readCookie(VIBRATE_COOKIE) !== '0');

  /** The player's own choice, remembered for the next game. */
  setEnabled(enabled: boolean): void {
    this.enabled.set(enabled);
    writeCookie(VIBRATE_COOKIE, enabled ? '1' : '0');
  }

  /**
   * Buzz once — if the player wants it, and the device can. A browser only lets a page vibrate
   * once the player has tapped it: before that the call is refused, with an error in the console.
   * So a game opened on the player's own turn stays quiet until their first tap.
   */
  yourTurn(): void {
    // A browser that doesn't say whether the page was tapped: just try.
    const tapped = navigator.userActivation?.hasBeenActive ?? true;
    if (this.enabled() && tapped && 'vibrate' in navigator) navigator.vibrate(BUZZ_MS);
  }
}
