import { BoardGeometry, GeomPlayer, buildBoard } from './board-geometry';
import { buildLargeBoard } from './large/large-board';
import { buildLargeRoundTable } from './large/large-round-table';

/** The large boards a player can choose (Settings, for weaker eyes). */
export type LargeLayoutChoice = 'round' | 'blocks';

/** The board to draw, and whether it is one of the large layouts, whose nests are round discs. */
export interface ChosenBoard {
  geometry: BoardGeometry;
  largeLayout: boolean;
}

/**
 * The board for `players` seen by `viewerId`: with a large board chosen, the round table with its
 * nests inside, or the block layout for the table's size — 2 or 3 players have none, and get the
 * round table. With none chosen, the round table as it always was.
 */
export function boardFor(
  players: GeomPlayer[],
  viewerId: string,
  large: LargeLayoutChoice | undefined,
): ChosenBoard {
  if (!large) return { geometry: buildBoard(players, viewerId), largeLayout: false };
  const blocks = large === 'blocks' ? buildLargeBoard(players, viewerId) : undefined;
  return { geometry: blocks ?? buildLargeRoundTable(players, viewerId), largeLayout: true };
}
