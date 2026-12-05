import { BoardGeometry, GeomPlayer, buildBoard } from './board-geometry';
import { fitToTiles } from './fit-to-tiles';
import { buildLargeBoard } from './large/large-board';

/** The board to draw, and whether it is one of the large layouts, whose nests are round discs. */
export interface ChosenBoard {
  geometry: BoardGeometry;
  largeLayout: boolean;
}

/**
 * The board for `players` seen by `viewerId`. With the large board on (Settings, for weaker eyes)
 * that is the large layout for the table's size, or — for 2 or 3 players, who have none — the
 * cross grown to fill the phone. With it off, the cross as it always was.
 */
export function boardFor(players: GeomPlayer[], viewerId: string, large: boolean): ChosenBoard {
  const layout = large ? buildLargeBoard(players, viewerId) : undefined;
  if (layout) return { geometry: layout, largeLayout: true };
  const cross = buildBoard(players, viewerId);
  return { geometry: large ? fitToTiles(cross) : cross, largeLayout: false };
}
