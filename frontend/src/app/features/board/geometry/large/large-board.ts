import { BOARD_SIZE, BoardGeometry, GeomPlayer, Pt, Tile } from '../board-geometry';
import { LargeLayout, largeLayoutFor } from './large-layouts';
import { prongMouth } from './prong-mouth';
import { trackBetween } from './track-between';
import { NEST_HOLES } from './nest-holes';

const TILES_PER_SECTION = 16;
const FINISH_TILES = 4;
/** Room kept round the outermost tiles, in grid steps: half a pawn standing on them. */
const MARGIN = 0.75;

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
