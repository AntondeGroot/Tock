import { H4 } from './layouts/h4';
import { COMB_5 } from './layouts/comb-5';
import { COMB_6 } from './layouts/comb-6';
import { SIDES_7 } from './layouts/sides-7';
import { COMB_8 } from './layouts/comb-8';

/**
 * The large board's layouts (Settings, for weaker eyes), one per player count, as designed in the
 * mockups. Each is a closed loop of track drawn on a grid where one step is one tile: its corners,
 * clockwise on screen (y down), every corner on whole grid points. Walking the corners gives 16
 * tiles per player.
 *
 * Every layout keeps one empty tile between two stretches of track that run side by side. Each
 * player's section ends on a prong of its own, with the start tile on the prong's outer edge.
 */
export interface LargeLayout {
  /** The loop's corners, clockwise on screen, in grid steps. */
  corners: [number, number][];
  /** How many steps from the first corner seat 0's start tile lies. */
  startOffset: number;
  /** The middle of each seat's round nest, seat 0 first, in grid steps. */
  nests: [number, number][];
  /** The seat the viewer is shown in: nearest their own cards, at the bottom left. */
  viewerSeat: number;
}

/** The large layout for a table of `players`; none for 2 or 3, which keep the cross. */
export function largeLayoutFor(players: number): LargeLayout | undefined {
  return { 4: H4, 5: COMB_5, 6: COMB_6, 7: SIDES_7, 8: COMB_8 }[players];
}
