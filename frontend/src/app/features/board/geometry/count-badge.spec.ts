import { describe, expect, it } from 'vitest';
import { BOARD_SIZE, BoardGeometry, Pt, buildBoard } from './board-geometry';
import { countBadgeSpot } from './count-badge';
import { fitToTiles } from './fit-to-tiles';
import { buildLargeBoard } from './large/large-board';

const seats = (n: number) => Array.from({ length: n }, (_, i) => ({ id: `p${i}`, playerInt: i }));

const distance = (a: Pt, b: Pt) => Math.hypot(a.x - b.x, a.y - b.y);

/** The middle of a player's four nest tiles. */
function nestMiddle(g: BoardGeometry, playerId: string): Pt {
  const nest = g.tiles.filter((t) => t.playerId === playerId && t.tileNr < 0);
  return {
    x: nest.reduce((sum, t) => sum + t.x, 0) / nest.length,
    y: nest.reduce((sum, t) => sum + t.y, 0) / nest.length,
  };
}

describe('countBadgeSpot', () => {
  // The badge stands in for the player's fan, so it must read as theirs — right beside their nest
  // — and stay readable: inside the board, and clear of every tile (a full cell from any tile's
  // centre), so it never hides a pawn. Checked for every seat on the large board, 2 to 8 players.
  it.each([2, 3, 4, 5, 6, 7, 8])(
    'puts each badge beside its nest, on the board and off the track (%i players)',
    (n) => {
      const g = fitToTiles(buildBoard(seats(n), 'p0'));

      for (const { id } of seats(n)) {
        const badge = countBadgeSpot(g, id)!;
        const cells = (length: number) => length / g.cellDistance;

        expect(cells(distance(badge, nestMiddle(g, id)))).toBeLessThanOrEqual(2);
        expect(badge.x).toBeGreaterThan(0);
        expect(badge.y).toBeGreaterThan(0);
        expect(badge.x).toBeLessThan(BOARD_SIZE);
        expect(badge.y).toBeLessThan(BOARD_SIZE);
        const nearestTile = Math.min(...g.tiles.map((t) => distance(t, badge)));
        expect(cells(nearestTile)).toBeGreaterThanOrEqual(1);
      }
    },
  );

  // A large layout is taller than wide — for 8 players, over 1,000 board units against a width of
  // 600 — so the players seated low on it get their badge low on the board too: below 600, still
  // within the board's own height, right beside their nest.
  it('puts badges anywhere down a tall board, within its height', () => {
    const g = buildLargeBoard(seats(8), 'p0')!;

    const badges = seats(8).map(({ id }) => ({ id, badge: countBadgeSpot(g, id) }));

    for (const { id, badge } of badges) {
      expect(badge, `a badge for ${id}`).toBeDefined();
      expect(badge!.y).toBeLessThan(g.height);
      expect(distance(badge!, nestMiddle(g, id)) / g.cellDistance).toBeLessThanOrEqual(2);
    }
    expect(Math.max(...badges.map(({ badge }) => badge!.y))).toBeGreaterThan(BOARD_SIZE);
  });
});
