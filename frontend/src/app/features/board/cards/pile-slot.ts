import { computed } from '@angular/core';
import { PileOwner } from './pile-owner';
import { LargeTable, pileSpot } from './table-layout';

/** The large layout's pile slot: where it lies, and the colour of whoever played the top card. */
export interface PileSlotVM {
  x: number;
  y: number;
  /** How large the pile's cards are drawn, so the frame fits round them. */
  scale: number;
  /** The seat colour of the player whose card is on top; undefined while that isn't known. */
  color: string | undefined;
}

/**
 * The pile's slot on a large layout — none on the usual board, whose pile lies in the middle of the
 * cross. Feed it the card counts the board shows, as they change, so it knows who played last.
 */
export class PileSlot {
  private readonly owner = new PileOwner();

  readonly slot = computed((): PileSlotVM | undefined => {
    const table = this.largeTable();
    if (table === undefined) return undefined;
    const playerId = this.owner.playerId();
    return { ...pileSpot(table), color: playerId && this.colorOf(playerId) };
  });

  constructor(
    private readonly largeTable: () => LargeTable | undefined,
    private readonly colorOf: (playerId: string) => string,
  ) {}

  react(counts: Record<string, number>): void {
    this.owner.react(counts);
  }
}
