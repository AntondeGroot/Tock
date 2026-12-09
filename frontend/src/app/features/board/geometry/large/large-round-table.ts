import { BoardGeometry, GeomPlayer, Pt, Tile, buildBoard } from '../board-geometry';
import { fitToTiles } from '../fit-to-tiles';
import { NEST_HOLES } from './nest-holes';
import { prongMouth } from './prong-mouth';
import { trackBetween } from './track-between';

const TILES_PER_SECTION = 16;
const FINISH_TILES = [16, 17, 18, 19];
/** How far up the prong from its tip the middle of the nest lies, in tiles. */
const NEST_INWARD = 1.6;
/** How far up the prong the card-count badge lies: above the nest, beside the lane's far end. */
const BADGE_INWARD = 3.7;
/** The two free columns beside the lane, where the nest and the badge lie: their middle, in tiles. */
const FREE_COLUMNS = 0.5;
/** How far round its middle a tile reaches, in tiles: the tile itself and a little room. */
const TILE_REACH = 0.55;
/** A card's width over its height (the compact card: 46 × 64). */
const CARD_ASPECT = 46 / 64;

/**
 * The large round table (Settings, for weaker eyes): today's round table, with everything moved off
 * its edge so it can grow to fill the phone's width. On each player's prong the start tile moves one
 * tile on, onto the prong's corner, and the finish lane moves along with the tile before it; that
 * leaves two free columns beside the lane, where the nest now lies as a round disc. With the nests
 * inside and the cards shown as counts, the outer tiles may reach the edge of the board. Its middle
 * stays free, as on today's round table, and the played pile lies there.
 */
export function buildLargeRoundTable(players: GeomPlayer[], viewerId: string): BoardGeometry {
  const cross = buildBoard(players, viewerId);
  const seats = [...players].sort((a, b) => a.playerInt - b.playerInt);
  const prongs = seats.map((player, i) => {
    const previousId = seats[(i + seats.length - 1) % seats.length].id;
    return { previousId, playerId: player.id, frame: prongFrame(cross, previousId, player.id) };
  });
  const tiles = prongs.flatMap((prong) => prongTiles(cross, prong));
  const badges = new Map(
    prongs.map(({ playerId, frame }) => [
      playerId,
      frame.toward(frame.tip, FREE_COLUMNS, BADGE_INWARD),
    ]),
  );
  const track = seats.flatMap((player) =>
    Array.from({ length: TILES_PER_SECTION }, (_, t) => find(tiles, player.id, t)!),
  );
  const middle = ringMiddle(track);
  return fitToTiles({
    tiles,
    height: cross.height,
    cellDistance: cross.cellDistance,
    position: (playerId, tileNr) => {
      const tile = find(tiles, playerId, tileNr);
      return tile && { x: tile.x, y: tile.y };
    },
    deckSegment: (playerId) => prongMouth(tiles, cross.cellDistance, playerId),
    trackBetween: (from, to) => trackBetween(track, from, to),
    countBadgeSpot: (playerId) => badges.get(playerId),
    middle,
    middleRoom: middleRoom(middle, tiles, cross.cellDistance),
  });
}

/** The ring's middle: the track runs round it evenly, so its tiles' average, which is free. */
function ringMiddle(track: Pt[]): Pt {
  return {
    x: track.reduce((sum, t) => sum + t.x, 0) / track.length,
    y: track.reduce((sum, t) => sum + t.y, 0) / track.length,
  };
}

/**
 * How wide an upright, card-shaped box round `middle` may be before it reaches a tile: a tile is
 * clear of it when it lies beyond the box's side or beyond its top or bottom.
 */
function middleRoom(middle: Pt, tiles: Tile[], cell: number): number {
  const reach = TILE_REACH * cell;
  return Math.min(
    ...tiles.map((t) => {
      const across = 2 * (Math.abs(t.x - middle.x) - reach);
      const along = 2 * (Math.abs(t.y - middle.y) - reach) * CARD_ASPECT;
      return Math.max(across, along);
    }),
  );
}

/** One player's prong: whose it is, whose track comes in by it, and its directions. */
interface Prong {
  previousId: string;
  playerId: string;
  frame: ReturnType<typeof prongFrame>;
}

const find = (tiles: Tile[], playerId: string, tileNr: number) =>
  tiles.find((t) => t.playerId === playerId && t.tileNr === tileNr);

/**
 * The tiles of one prong, moved from where the cross has them: its track one tile on (the previous
 * player's 15 onto the old start, the start onto the corner), its finish lane along with them, and
 * its nest in the free columns on the lane's other side.
 */
function prongTiles(cross: BoardGeometry, { previousId, playerId, frame }: Prong): Tile[] {
  const at = (id: string, tileNr: number): Pt => cross.position(id, tileNr)!;
  const track = Array.from({ length: TILES_PER_SECTION - 1 }, (_, t) => ({
    playerId,
    tileNr: t,
    ...at(playerId, t + 1),
  }));
  const lane = FINISH_TILES.map((tileNr) => ({
    playerId,
    tileNr,
    ...frame.toward(at(playerId, tileNr), -1, 0),
  }));
  const nestMiddle = frame.toward(frame.tip, FREE_COLUMNS, NEST_INWARD);
  const nest = NEST_HOLES.map((hole, h) => ({
    playerId,
    tileNr: -1 - h,
    ...frame.toward(nestMiddle, hole.x, hole.y),
  }));
  return [...track, { playerId: previousId, tileNr: 15, ...at(playerId, 0) }, ...lane, ...nest];
}

/**
 * A prong's own directions, in tiles: `across` from its finish lane toward the leg the track comes
 * in by, `inward` up the lane toward the middle of the board. `tip` is where the lane started.
 */
function prongFrame(cross: BoardGeometry, previousId: string, playerId: string) {
  const cell = cross.cellDistance;
  const entry = cross.position(previousId, 15)!;
  const oldStart = cross.position(playerId, 0)!;
  const firstFinish = cross.position(playerId, 16)!;
  const across = { x: (entry.x - oldStart.x) / cell, y: (entry.y - oldStart.y) / cell };
  const inward = { x: (firstFinish.x - entry.x) / cell, y: (firstFinish.y - entry.y) / cell };
  return {
    tip: entry,
    /** The point `a` tiles across and `b` tiles inward from `p`. */
    toward: (p: Pt, a: number, b: number): Pt => ({
      x: p.x + (across.x * a + inward.x * b) * cell,
      y: p.y + (across.y * a + inward.y * b) * cell,
    }),
  };
}
