import { describe, expect, it } from 'vitest';
import { BOARD_SIZE, BoardGeometry, Pt, Tile } from '../board-geometry';
import { buildLargeBoard } from './large-board';

const TABLE_SIZES = [4, 5, 6, 7, 8];

const seats = (n: number) => Array.from({ length: n }, (_, i) => ({ id: `p${i}`, playerInt: i }));

/** Every track tile in the order a pawn moves over them: each player's 0–15, player after player. */
const trackInPlayOrder = (board: BoardGeometry, n: number): Pt[] =>
  seats(n).flatMap(({ id }) => Array.from({ length: 16 }, (_, nr) => board.position(id, nr)!));

const distance = (a: Pt, b: Pt) => Math.hypot(a.x - b.x, a.y - b.y);

/** Tolerance for floating-point rounding, in tiles. */
const ROUNDING = 1e-9;

/** Every two different items of a list, once each, with their places in it. */
function pairs<T>(items: T[]): { a: T; b: T; i: number; j: number }[] {
  return items.flatMap((a, i) => items.slice(i + 1).map((b, k) => ({ a, b, i, j: i + 1 + k })));
}

/** Two holes of the same nest: the only tiles that sit closer than a tile apart. */
const inSameNest = (a: Tile, b: Tile) => a.playerId === b.playerId && a.tileNr < 0 && b.tileNr < 0;

/** Every tile number a player owns, in order: the nest −4 to −1, the track 0–15, the finish 16–19. */
const OWN_TILES = Array.from({ length: 24 }, (_, i) => i - 4);

describe('buildLargeBoard', () => {
  // The rules address a tile by its player and number, whatever the board looks like. So every
  // player must own exactly the tiles they own on the cross — 16 of track, a finish lane of 4 and
  // a nest of 4 — each one once, or a move would have nowhere to land.
  it.each(TABLE_SIZES)('gives each of %i players their 24 tiles, each once', (n) => {
    const board = buildLargeBoard(seats(n), 'p0')!;

    for (const { id } of seats(n)) {
      const own = board.tiles.filter((t) => t.playerId === id).map((t) => t.tileNr);
      own.sort((a, b) => a - b);
      expect(own).toEqual(OWN_TILES);
    }
    expect(board.tiles).toHaveLength(24 * n);
  });

  // A pawn moves tile by tile, so the track must be one unbroken loop in the order of play: every
  // tile one step from the next, a player's tile 15 one step from the next player's start, and the
  // last player's tile 15 one step from the first player's start, closing the loop.
  it.each(TABLE_SIZES)('runs the track as one closed loop in play order (%i players)', (n) => {
    const board = buildLargeBoard(seats(n), 'p0')!;

    const track = trackInPlayOrder(board, n);
    track.forEach((tile, i) => {
      const next = track[(i + 1) % track.length];
      expect(distance(tile, next)).toBeCloseTo(board.cellDistance);
    });
  });

  // Weaker eyes must be able to follow the track, so it never runs right alongside itself: two
  // stretches that pass each other keep an empty tile between them (2 tiles apart, centre to
  // centre). And no tile touches another — only the four holes of one nest sit closer together.
  it.each(TABLE_SIZES)(
    'keeps the track apart from itself and every tile apart (%i players)',
    (n) => {
      const board = buildLargeBoard(seats(n), 'p0')!;
      const track = trackInPlayOrder(board, n);
      const stepsAlongTrack = (i: number, j: number) => Math.min(j - i, track.length - (j - i));
      const tilesApart = (a: Pt, b: Pt) => distance(a, b) / board.cellDistance;

      const passing = pairs(track).filter(({ i, j }) => stepsAlongTrack(i, j) > 2);
      const closestPassing = Math.min(...passing.map(({ a, b }) => tilesApart(a, b)));
      expect(closestPassing).toBeGreaterThanOrEqual(2 - ROUNDING);

      const separate = pairs(board.tiles).filter(({ a, b }) => !inSameNest(a, b));
      const closestTiles = Math.min(...separate.map(({ a, b }) => tilesApart(a, b)));
      expect(closestTiles).toBeGreaterThanOrEqual(1 - ROUNDING);
    },
  );

  // As on the cross, a pawn turns into its finish lane from the tile before its own start — the
  // previous player's tile 15 — and walks 16, 17, 18, 19 one step at a time, in a straight line
  // away from the track: 4 tiles from the entry, the last tile is 4 tiles away.
  it.each(TABLE_SIZES)(
    'leads each finish lane straight in from the tile before the start (%i players)',
    (n) => {
      const board = buildLargeBoard(seats(n), 'p0')!;
      const tilesApart = (a: Pt, b: Pt) => distance(a, b) / board.cellDistance;

      seats(n).forEach(({ id }, i) => {
        const previous = seats(n)[(i + n - 1) % n].id;
        const lane = [
          board.position(previous, 15)!,
          ...[16, 17, 18, 19].map((nr) => board.position(id, nr)!),
        ];
        lane.slice(1).forEach((tile, step) => expect(tilesApart(lane[step], tile)).toBeCloseTo(1));
        expect(tilesApart(lane[0], lane[4])).toBeCloseTo(4);
      });
    },
  );

  // Every player sees the board from their own seat, nearest their cards: their start tile sits in
  // the bottom-left quarter of the board — or, with 7 players, at the bottom in the middle, on the
  // section that hangs below. Whoever is looking, their start lands on that same spot.
  it.each(TABLE_SIZES)('seats every viewer at the same spot, bottom left (%i players)', (n) => {
    const seen = seats(n).map(({ id }) => buildLargeBoard(seats(n), id)!.position(id, 0)!);
    const board = buildLargeBoard(seats(n), 'p0')!;

    const [spot, ...others] = seen;
    for (const start of others) expect(distance(start, spot)).toBeCloseTo(0);
    expect(spot.y).toBeGreaterThan(board.height / 2);
    if (n === 7) expect(spot.x).toBeCloseTo(BOARD_SIZE / 2, -1);
    else expect(spot.x).toBeLessThan(BOARD_SIZE / 2);
  });

  // The board fills the phone's width: its outermost tiles, plus room for half a pawn standing on
  // them, reach both sides. Its height is whatever the layout needs at that size — taller than wide
  // for every large layout — and the board says so, so the page can give it that room.
  it.each(TABLE_SIZES)('fills the width and reports the height it needs (%i players)', (n) => {
    const board = buildLargeBoard(seats(n), 'p0')!;
    const halfPawn = 0.75 * board.cellDistance;
    const xs = board.tiles.map((t) => t.x);
    const ys = board.tiles.map((t) => t.y);

    expect(Math.min(...xs) - halfPawn).toBeCloseTo(0);
    expect(Math.max(...xs) + halfPawn).toBeCloseTo(BOARD_SIZE);
    expect(Math.min(...ys) - halfPawn).toBeCloseTo(0);
    expect(Math.max(...ys) + halfPawn).toBeCloseTo(board.height);
    expect(board.height).toBeGreaterThan(BOARD_SIZE);
  });

  // The gold turn streak lies across the open end of the player's prong: one tile past the end of
  // their finish lane, square to the lane, spanning the opening (at least 2 tiles) without lying on
  // any tile — so it reads as "this player's turn" and never hides a pawn.
  it.each(TABLE_SIZES)(
    "lays each player's streak across the mouth of their prong (%i players)",
    (n) => {
      const board = buildLargeBoard(seats(n), 'p0')!;
      const cell = board.cellDistance;

      for (const { id } of seats(n)) {
        const [a, b] = board.deckSegment(id)!;
        const [third, last] = [board.position(id, 18)!, board.position(id, 19)!];
        const along = { x: (last.x - third.x) / cell, y: (last.y - third.y) / cell };
        const mouth = { x: last.x + along.x * cell, y: last.y + along.y * cell };

        const across = { x: (b.x - a.x) / cell, y: (b.y - a.y) / cell };
        expect(across.x * along.x + across.y * along.y).toBeCloseTo(0);
        expect(distance(a, mouth) + distance(mouth, b)).toBeCloseTo(distance(a, b));
        expect(distance(a, b) / cell).toBeGreaterThanOrEqual(2 - ROUNDING);
        const nearestTile = (p: Pt) => Math.min(...board.tiles.map((t) => distance(p, t) / cell));
        for (const point of [a, mouth, b])
          expect(nearestTile(point)).toBeGreaterThanOrEqual(0.6 - ROUNDING);
      }
    },
  );

  // Two or three players already have big tiles on the cross, so there is no large layout for
  // them: the board then keeps the cross, fitted to the phone.
  it.each([2, 3])('has no large layout for %i players', (n) => {
    expect(buildLargeBoard(seats(n), 'p0')).toBeUndefined();
  });
});
