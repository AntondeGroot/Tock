import { Pt, Tile } from '../board-geometry';

const TILES_PER_SECTION = 16;
/** How close to a tile a point of the prong's mouth may lie, in tiles. */
const MOUTH_CLEARANCE = 0.6;
/** The furthest the mouth reaches either side of the lane, in tiles. */
const MOUTH_REACH = 3;

/**
 * Where the player's hand "sits" on this board: a line across the open end of their prong, one
 * tile past the end of their finish lane and square to it — where the turn streak is drawn.
 */
export function prongMouth(tiles: Tile[], cell: number, playerId: string): [Pt, Pt] | undefined {
  const lane = tiles.filter((t) => t.playerId === playerId && t.tileNr >= TILES_PER_SECTION);
  const [third, last] = [lane.find((t) => t.tileNr === 18), lane.find((t) => t.tileNr === 19)];
  if (!third || !last) return undefined;
  const along = { x: (last.x - third.x) / cell, y: (last.y - third.y) / cell };
  const across = { x: -along.y, y: along.x };
  const middle = { x: last.x + along.x * cell, y: last.y + along.y * cell };
  const pointAt = (k: number) => ({
    x: middle.x + across.x * k * cell,
    y: middle.y + across.y * k * cell,
  });
  const free = (k: number) =>
    tiles.every(
      (t) => Math.hypot(t.x - pointAt(k).x, t.y - pointAt(k).y) >= MOUTH_CLEARANCE * cell,
    );
  const reach = (direction: 1 | -1) => {
    let k = 0;
    while (k < MOUTH_REACH && free(direction * (k + 1))) k++;
    return direction * k;
  };
  return [pointAt(reach(-1)), pointAt(reach(1))];
}
