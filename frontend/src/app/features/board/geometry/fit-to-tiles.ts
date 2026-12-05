import { BOARD_SIZE, BoardGeometry, Pt, Tile } from './board-geometry';

/** A pawn stands about 1.43 cells wide (board.scss): half of it may reach past the outer tiles. */
const MARGIN_IN_CELLS = 0.75;

/**
 * The same board, grown until its outermost tiles (and the pawns on them) reach the edge of the
 * square: the usual board keeps a margin inside its square for the card fans around it, which the
 * large board shows as count badges instead. Every tile keeps its place relative to the others.
 */
export function fitToTiles(g: BoardGeometry, boardSize = BOARD_SIZE): BoardGeometry {
  const margin = g.cellDistance * MARGIN_IN_CELLS;
  const xs = g.tiles.map((t) => t.x);
  const ys = g.tiles.map((t) => t.y);
  const box = {
    minX: Math.min(...xs) - margin,
    minY: Math.min(...ys) - margin,
    maxX: Math.max(...xs) + margin,
    maxY: Math.max(...ys) + margin,
  };
  const scale = boardSize / Math.max(box.maxX - box.minX, box.maxY - box.minY);
  const centre: Pt = { x: (box.minX + box.maxX) / 2, y: (box.minY + box.maxY) / 2 };
  const fit = (p: Pt): Pt => ({
    x: boardSize / 2 + (p.x - centre.x) * scale,
    y: boardSize / 2 + (p.y - centre.y) * scale,
  });

  const tiles: Tile[] = g.tiles.map((t) => ({ ...t, ...fit(t) }));
  return {
    tiles,
    height: boardSize,
    cellDistance: g.cellDistance * scale,
    position: (playerId, tileNr) => {
      const p = g.position(playerId, tileNr);
      return p && fit(p);
    },
    deckSegment: (playerId) => {
      const segment = g.deckSegment(playerId);
      return segment && [fit(segment[0]), fit(segment[1])];
    },
  };
}
