import { computed, inject, untracked } from '@angular/core';
import { TurnVibration } from './turn-vibration.service';

/**
 * Tells the viewer their turn has come — a buzz, and on the large board a gold screen edge — at
 * the moment they can act on it. The turn passes to them while the last move's pawns are still
 * walking or a new round is still dealing in; announcing it then would send them to a board they
 * cannot play on yet.
 */
export class TurnAlert {
  /** It is the viewer's turn and the board has settled: they can make their move now. */
  readonly ready = computed(
    () => this.isMyTurn() && !this.pawns.moving() && !this.cards.dealingNewRound(),
  );

  private buzzedThisTurn = false;

  constructor(
    private readonly isMyTurn: () => boolean,
    private readonly pawns: { moving(): boolean },
    private readonly cards: { dealingNewRound(): boolean },
    private readonly vibration = inject(TurnVibration),
  ) {}

  /** Buzzes once per turn, as it becomes ready. Call it on every change. */
  buzzWhenReady(): void {
    if (!this.isMyTurn()) {
      this.buzzedThisTurn = false;
      return;
    }
    if (!this.ready() || this.buzzedThisTurn) return;
    this.buzzedThisTurn = true;
    untracked(() => this.vibration.yourTurn());
  }
}
