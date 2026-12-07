import { describe, expect, it } from 'vitest';
import { buildLargeRoundTable } from './large-round-table';

const seats = (n: number) => Array.from({ length: n }, (_, i) => ({ id: `p${i}`, playerInt: i }));

describe('buildLargeRoundTable', () => {
  // The start tile moves one tile on, onto the corner of the player's prong: there the track turns,
  // so the way in (from the previous player's 15) and the way on (to tile 1) meet at a right angle.
  // On today's round table the start lies mid-row, where the two run in one straight line.
  it.each([2, 3, 4, 5, 6, 7, 8])('puts every start tile on its prong corner, %i players', (n) => {
    const g = buildLargeRoundTable(seats(n), 'p0');

    for (let i = 0; i < n; i++) {
      const previous = g.position(`p${(i + n - 1) % n}`, 15)!;
      const start = g.position(`p${i}`, 0)!;
      const next = g.position(`p${i}`, 1)!;
      const wayIn = { x: start.x - previous.x, y: start.y - previous.y };
      const wayOn = { x: next.x - start.x, y: next.y - start.y };

      const cosine =
        (wayIn.x * wayOn.x + wayIn.y * wayOn.y) /
        (Math.hypot(wayIn.x, wayIn.y) * Math.hypot(wayOn.x, wayOn.y));

      expect(cosine).toBeCloseTo(0, 2);
    }
  });
});
