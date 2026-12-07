import { describe, expect, it } from 'vitest';
import { buildBoard } from './board-geometry';
import { boardFor } from './board-for';
import { buildLargeBoard } from './large/large-board';
import { buildLargeRoundTable } from './large/large-round-table';

const seats = (n: number) => Array.from({ length: n }, (_, i) => ({ id: `p${i}`, playerInt: i }));

describe('boardFor', () => {
  // Which board a player sees: with the large board off, always the round table as it was. With the
  // blocks chosen, the block layout for the table — and for 2 or 3 players, who have none, the large
  // round table. Both large boards have round nests.
  it.each([
    ['off, 5 players', undefined, 5, buildBoard(seats(5), 'p0'), false],
    ['blocks, 5 players', 'blocks' as const, 5, buildLargeBoard(seats(5), 'p0')!, true],
    ['blocks, 3 players', 'blocks' as const, 3, buildLargeRoundTable(seats(3), 'p0'), true],
  ])('large board %s: draws the right board', (_case, large, n, expected, largeLayout) => {
    const chosen = boardFor(seats(n), 'p0', large);

    expect(chosen.geometry.tiles).toEqual(expected.tiles);
    expect(chosen.geometry.height).toBe(expected.height);
    expect(chosen.largeLayout).toBe(largeLayout);
  });
});
