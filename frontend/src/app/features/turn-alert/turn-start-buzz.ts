import { untracked } from '@angular/core';
import { TurnVibration } from './turn-vibration.service';

/**
 * Buzzes once as the viewer's turn starts — the moment it becomes theirs, not on every update
 * while it stays theirs. Feed it whether it is the viewer's turn, on every change.
 */
export class TurnStartBuzz {
  private wasMyTurn = false;

  constructor(private readonly vibration: TurnVibration) {}

  react(isMyTurn: boolean): void {
    if (isMyTurn && !this.wasMyTurn) untracked(() => this.vibration.yourTurn());
    this.wasMyTurn = isMyTurn;
  }
}
