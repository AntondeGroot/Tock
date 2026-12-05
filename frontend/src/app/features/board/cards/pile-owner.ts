import { signal } from '@angular/core';

/**
 * Who played the card on top of the pile, for the large board's coloured pile slot. The server
 * lists the played cards but not who played them, so this reads it off the card counts as the
 * board shows them: the player whose hand shrank put the top card there. A new round, which deals
 * cards and starts a fresh pile, clears it. A team trade (one card out of each hand, one in) puts
 * nothing on the pile and leaves it as it was. Until the first play it sees, nobody is known.
 */
export class PileOwner {
  private readonly owner = signal<string | undefined>(undefined);
  /** The player whose card is on top of the pile, or undefined when that isn't known. */
  readonly playerId = this.owner.asReadonly();
  private before: Record<string, number> | undefined;

  /** Feed it the counts the board shows, every time they change. */
  react(counts: Record<string, number>): void {
    const before = this.before;
    this.before = counts;
    if (!before) return;
    const ids = Object.keys(counts);
    const dropped = ids.filter((id) => counts[id] < (before[id] ?? 0));
    const grew = ids.filter((id) => counts[id] > (before[id] ?? 0));
    if (grew.length > 0 && dropped.length === 0) this.owner.set(undefined);
    else if (dropped.length === 1 && grew.length === 0) this.owner.set(dropped[0]);
  }
}
