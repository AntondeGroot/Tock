import { BOARD_SIZE, BoardGeometry, Pt, Tile } from './board-geometry';

/** A pawn stands about 1.43 cells wide (board.scss): half of it may reach past the outer tiles. */
const MARGIN_IN_CELLS = 0.75;

/**
 * The same board, grown until its outermost tiles (and the pawns on them) reach the left and right
 * edges, and only as tall as its tiles then need: the usual board keeps a margin inside its square
 * for the card fans around it, which the large board shows as count badges instead. A table wider
 * than tall (5 or 7 players) so gives the screen's height back, which lets the board grow wider
 * when the height is what holds it back. Every tile keeps its place relative to the others.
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
  const scale = boardSize / (box.maxX - box.minX);
  const fit = (p: Pt): Pt => ({ x: (p.x - box.minX) * scale, y: (p.y - box.minY) * scale });

  const tiles: Tile[] = g.tiles.map((t) => ({ ...t, ...fit(t) }));
  return {
    tiles,
    height: (box.maxY - box.minY) * scale,
    cellDistance: g.cellDistance * scale,
    position: (playerId, tileNr) => {
      const p = g.position(playerId, tileNr);
      return p && fit(p);
    },
    deckSegment: (playerId) => {
      const segment = g.deckSegment(playerId);
      return segment && [fit(segment[0]), fit(segment[1])];
    },
    trackBetween: g.trackBetween && ((from, to) => g.trackBetween!(from, to).map(fit)),
    countBadgeSpot: (playerId) => {
      const spot = g.countBadgeSpot?.(playerId);
      return spot && fit(spot);
    },
    middle: g.middle && fit(g.middle),
    middleRoom: g.middleRoom && g.middleRoom * scale,
  };
}
