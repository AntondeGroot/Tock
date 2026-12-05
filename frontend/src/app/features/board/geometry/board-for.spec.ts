import { describe, expect, it } from 'vitest';
import { buildBoard } from './board-geometry';
import { boardFor } from './board-for';
import { fitToTiles } from './fit-to-tiles';
import { buildLargeBoard } from './large/large-board';

const seats = (n: number) => Array.from({ length: n }, (_, i) => ({ id: `p${i}`, playerInt: i }));

describe('boardFor', () => {
  // Which board a player sees: with the large board off, always the cross as it was. With it on,
  // the large layout for the table — and for 2 or 3 players, who have no large layout, the cross
  // grown to fill the phone. Only the large layouts have round nests.
  it.each([
    ['off, 5 players', false, 5, buildBoard(seats(5), 'p0'), false],
    ['on, 5 players', true, 5, buildLargeBoard(seats(5), 'p0')!, true],
    ['on, 3 players', true, 3, fitToTiles(buildBoard(seats(3), 'p0')), false],
  ])('large board %s: draws the right board', (_case, large, n, expected, largeLayout) => {
    const chosen = boardFor(seats(n), 'p0', large);

    expect(chosen.geometry.tiles).toEqual(expected.tiles);
    expect(chosen.geometry.height).toBe(expected.height);
    expect(chosen.largeLayout).toBe(largeLayout);
  });
});
