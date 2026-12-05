import { BOARD_SIZE, BoardGeometry, GeomPlayer, Pt, Tile, TileRef } from '../board-geometry';
import { LargeLayout, largeLayoutFor } from './large-layouts';

const TILES_PER_SECTION = 16;
const FINISH_TILES = 4;
/** A nest's four holes round its middle, in grid steps: a round nest of 1.9 tiles across. */
const NEST_HOLES: Pt[] = [
  { x: -0.4, y: -0.4 },
  { x: 0.4, y: -0.4 },
  { x: -0.4, y: 0.4 },
  { x: 0.4, y: 0.4 },
];
/** Room kept round the outermost tiles, in grid steps: half a pawn standing on them. */
const MARGIN = 0.75;
/** How close to a tile a point of the prong's mouth may lie, in tiles. */
const MOUTH_CLEARANCE = 0.6;
/** The furthest the mouth reaches either side of the lane, in tiles. */
const MOUTH_REACH = 3;

/** A tile on the layout's grid, before it is scaled to the board. */
type GridTile = Tile;

/**
 * The large board for `players`, seen by `viewerId`: the layout for that many players, with the
 * viewer in the seat nearest their cards. Undefined for 2 or 3 players, which keep the cross.
 *
 * Seats follow the play round the loop: a player's section is followed by the next player's, as on
 * the cross. Every section has 16 track tiles (0 is the start), a finish lane of 4 (16–19) leading
 * inward from the previous player's tile 15, and a nest (−1 to −4) in the holes of its round nest.
 */
export function buildLargeBoard(
  players: GeomPlayer[],
  viewerId: string,
  boardSize = BOARD_SIZE,
): BoardGeometry | undefined {
  const layout = largeLayoutFor(players.length);
  if (!layout) return undefined;
  const seats = seating(players, viewerId, layout);
  const loop = walk(layout.corners);
  const grid = [
    ...trackTiles(loop, layout, seats),
    ...finishTiles(loop, layout, seats),
    ...nestTiles(layout, seats),
  ];
  return toBoard(grid, loop.length, boardSize);
}

/** The player in each seat, seat 0 first: turned so the viewer sits in the layout's viewer seat. */
function seating(players: GeomPlayer[], viewerId: string, layout: LargeLayout): string[] {
  const n = players.length;
  const viewerInt = players.find((p) => p.id === viewerId)?.playerInt ?? 0;
  const seats: string[] = [];
  for (const p of players) seats[(p.playerInt - viewerInt + layout.viewerSeat + n) % n] = p.id;
  return seats;
}

/** Every grid point the loop passes, one step apart, starting at its first corner. */
function walk(corners: [number, number][]): Pt[] {
  const points: Pt[] = [];
  corners.forEach(([x, y], i) => {
    const [nx, ny] = corners[(i + 1) % corners.length];
    const steps = Math.abs(nx - x) + Math.abs(ny - y);
    for (let s = 0; s < steps; s++)
      points.push({ x: x + Math.sign(nx - x) * s, y: y + Math.sign(ny - y) * s });
  });
  return points;
}

/** The loop's point `i` steps on (or back) from its first corner. */
const at = (loop: Pt[], i: number): Pt => loop[((i % loop.length) + loop.length) % loop.length];

function trackTiles(loop: Pt[], layout: LargeLayout, seats: string[]): GridTile[] {
  return loop.map((p, i) => {
    const step = (((i - layout.startOffset) % loop.length) + loop.length) % loop.length;
    const seat = Math.floor(step / TILES_PER_SECTION);
    return { playerId: seats[seat], tileNr: step % TILES_PER_SECTION, ...p };
  });
}

/**
 * Each seat's finish lane: from the tile before its start — the previous seat's tile 15 — straight
 * inward, to the right of the way the track runs there (the loop runs clockwise on screen).
 */
function finishTiles(loop: Pt[], layout: LargeLayout, seats: string[]): GridTile[] {
  return seats.flatMap((playerId, seat) => {
    const start = layout.startOffset + TILES_PER_SECTION * seat;
    const entry = at(loop, start - 1);
    const before = at(loop, start - 2);
    const inward = { x: -(entry.y - before.y), y: entry.x - before.x };
    return Array.from({ length: FINISH_TILES }, (_, f) => ({
      playerId,
      tileNr: TILES_PER_SECTION + f,
      x: entry.x + inward.x * (f + 1),
      y: entry.y + inward.y * (f + 1),
    }));
  });
}

function nestTiles(layout: LargeLayout, seats: string[]): GridTile[] {
  return seats.flatMap((playerId, seat) => {
    const [x, y] = layout.nests[seat];
    return NEST_HOLES.map((hole, h) => ({
      playerId,
      tileNr: -1 - h,
      x: x + hole.x,
      y: y + hole.y,
    }));
  });
}

/**
 * The grid scaled to the board's width, with room for half a pawn round the outer tiles. The grid's
 * first `trackLength` tiles are the track, in the order the loop runs.
 */
function toBoard(grid: GridTile[], trackLength: number, boardSize: number): BoardGeometry {
  const minX = Math.min(...grid.map((t) => t.x)) - MARGIN;
  const minY = Math.min(...grid.map((t) => t.y)) - MARGIN;
  const width = Math.max(...grid.map((t) => t.x)) + MARGIN - minX;
  const height = Math.max(...grid.map((t) => t.y)) + MARGIN - minY;
  const cell = boardSize / width;
  const tiles = grid.map((t) => ({ ...t, x: (t.x - minX) * cell, y: (t.y - minY) * cell }));
  const find = (playerId: string, tileNr: number) =>
    tiles.find((t) => t.playerId === playerId && t.tileNr === tileNr);
  return {
    tiles,
    height: height * cell,
    cellDistance: cell,
    position: (playerId, tileNr) => {
      const t = find(playerId, tileNr);
      return t && { x: t.x, y: t.y };
    },
    deckSegment: (playerId) => prongMouth(tiles, cell, playerId),
    trackBetween: (from, to) => trackBetween(tiles.slice(0, trackLength), from, to),
  };
}

/**
 * The tiles between two track tiles, the short way round the loop: a move never goes further than
 * one section between two waypoints, and the loop is at least four sections long.
 */
function trackBetween(track: Tile[], from: TileRef, to: TileRef): Pt[] {
  const indexOf = (ref: TileRef) =>
    track.findIndex((t) => t.playerId === ref.playerId && t.tileNr === ref.tileNr);
  const [i, j] = [indexOf(from), indexOf(to)];
  if (i < 0 || j < 0) return [];
  const n = track.length;
  const ahead = (j - i + n) % n;
  const [step, count] = ahead <= n - ahead ? [1, ahead] : [-1, n - ahead];
  return Array.from({ length: Math.max(0, count - 1) }, (_, k) => {
    const t = track[(i + step * (k + 1) + n) % n];
    return { x: t.x, y: t.y };
  });
}

/**
 * Where the player's hand "sits" on this board: a line across the open end of their prong, one
 * tile past the end of their finish lane and square to it — where the turn streak is drawn.
 */
function prongMouth(tiles: Tile[], cell: number, playerId: string): [Pt, Pt] | undefined {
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
