import { describe, expect, it } from 'vitest';
import { BOARD_SIZE, BoardGeometry, Pt, buildBoard } from './board-geometry';
import { fitToTiles } from './fit-to-tiles';

/** Room kept around the outer tiles for half a pawn standing on them, in cells. */
const HALF_PAWN = 0.75;
/** Tolerance for floating-point rounding, in board units. */
const ROUNDING = 1e-9;

const seats = (n: number) => Array.from({ length: n }, (_, i) => ({ id: `p${i}`, playerInt: i }));

const distance = (a: Pt, b: Pt) => Math.hypot(a.x - b.x, a.y - b.y);

/** The box the board's tiles take up, with room for half a pawn all round. */
function footprint(g: BoardGeometry) {
  const margin = g.cellDistance * HALF_PAWN;
  const xs = g.tiles.map((t) => t.x);
  const ys = g.tiles.map((t) => t.y);
  const left = Math.min(...xs) - margin;
  const top = Math.min(...ys) - margin;
  return {
    left,
    top,
    width: Math.max(...xs) + margin - left,
    height: Math.max(...ys) + margin - top,
  };
}

describe('fitToTiles', () => {
  // The large board drops the margin the usual board keeps for its card fans: the outer tiles, plus
  // room for half a pawn standing on them, reach the edge of the square on its longer side — and
  // nothing sticks out past the edge.
  it.each([4, 5, 6, 8])('grows a %i-player board until its outer tiles reach the edge', (n) => {
    const fitted = fitToTiles(buildBoard(seats(n), 'p0'));

    const { left, top, width, height } = footprint(fitted);
    expect(Math.max(width, height)).toBeCloseTo(BOARD_SIZE);
    expect(left).toBeGreaterThanOrEqual(-ROUNDING);
    expect(top).toBeGreaterThanOrEqual(-ROUNDING);
  });

  // Growing must not bend the track: the board is only scaled up, so the distance between any two
  // tiles grows by the same factor as the step from one tile to the next. Checked on the first and
  // the last tile the board lists, which lie in different players' sections.
  it('keeps the shape of the track while it grows', () => {
    const board = buildBoard(seats(5), 'p0');

    const fitted = fitToTiles(board);

    const growth = fitted.cellDistance / board.cellDistance;
    const [first, last] = [board.tiles[0], board.tiles.at(-1)!];
    const [firstFitted, lastFitted] = [fitted.tiles[0], fitted.tiles.at(-1)!];
    expect(growth).toBeGreaterThan(1);
    expect(distance(firstFitted, lastFitted)).toBeCloseTo(distance(first, last) * growth);
  });
});
