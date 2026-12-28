import { Injectable, computed, signal } from '@angular/core';
import { Player } from './api';

/** From this many players on the table counts as big (see GameStore.bigTable). */
const BIG_TABLE_PLAYERS = 6;

/**
 * Small shared slice of game state so components outside the board (e.g. the
 * player list) can read it without re-subscribing to the SSE stream. The board
 * owns the connection and pushes the players here on every server update.
 */
@Injectable({ providedIn: 'root' })
export class GameStore {
  /** Players from the latest server push: name, colour, turn/active flags, medal place. */
  readonly players = signal<Player[]>([]);

  /**
   * A table of six or more players (the empty seats of a widened board don't count). On a phone it
   * gets a compact roster and a board that may use nearly the full width, its side opponents' cards
   * touching the screen edge; smaller tables keep room beside the board for those cards.
   */
  readonly bigTable = computed(
    () => this.players().filter((p) => p.placeholder !== true).length >= BIG_TABLE_PLAYERS,
  );

  /** Player ids in the order they finished (1st, 2nd, 3rd, …). */
  readonly winners = signal<string[]>([]);

  /**
   * The winners the banner has announced. A finish arrives while the winning pawn still walks, so
   * the roster shows a medal only from here: after the banner, never ahead of it.
   */
  readonly announcedWinners = signal<string[]>([]);

  /**
   * How long the pawns of the latest push still have to walk. A finish arrives in the same push
   * as the winning move, so anything that celebrates it waits this long to match the board.
   */
  readonly pawnsSettleMs = signal(0);

  /** The game option that refuses a move instead of letting a blocked pawn turn around. */
  readonly exactMoveRequired = signal(false);

  /** Whether teammates can trade a King or Ace in this game. */
  readonly teamCardTrade = signal(false);

  /** Every seated player has finished or left: no more turns, time to go back to the game room. */
  readonly gameOver = signal(false);

  /** The game is gone before it was over (the host ended it): back to the game room. */
  readonly gameEnded = signal(false);
}
