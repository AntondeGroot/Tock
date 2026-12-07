import { BOARD_SIZE, BoardGeometry, Pt } from './board-geometry';

/** How far from the middle of the nest the badge sits, in cells: just clear of its four tiles. */
const DISTANCE_IN_CELLS = 1.9;
/** The sides of the nest tried: every 45°. */
const DIRECTIONS = 8;

/**
 * Where a player's card-count badge goes: beside their nest, on whichever side leaves it most room
 * — furthest from any tile — and inside the board, unless the board keeps a place for it. Undefined
 * for a player without a nest.
 */
export function countBadgeSpot(g: BoardGeometry, playerId: string): Pt | undefined {
  const kept = g.countBadgeSpot?.(playerId);
  if (kept) return kept;
  const nest = g.tiles.filter((t) => t.playerId === playerId && t.tileNr < 0);
  if (nest.length === 0) return undefined;
  const middle: Pt = {
    x: nest.reduce((sum, t) => sum + t.x, 0) / nest.length,
    y: nest.reduce((sum, t) => sum + t.y, 0) / nest.length,
  };
  const reach = g.cellDistance * DISTANCE_IN_CELLS;
  const onBoard = (p: Pt) =>
    p.x >= g.cellDistance / 2 &&
    p.y >= g.cellDistance / 2 &&
    p.x <= BOARD_SIZE - g.cellDistance / 2 &&
    p.y <= g.height - g.cellDistance / 2;
  const room = (p: Pt) => Math.min(...g.tiles.map((t) => Math.hypot(t.x - p.x, t.y - p.y)));

  const candidates = Array.from({ length: DIRECTIONS }, (_, i) => {
    const angle = (2 * Math.PI * i) / DIRECTIONS;
    return { x: middle.x + Math.cos(angle) * reach, y: middle.y + Math.sin(angle) * reach };
  }).filter(onBoard);
  return candidates.reduce<Pt | undefined>(
    (best, p) => (best === undefined || room(p) > room(best) ? p : best),
    undefined,
  );
}
