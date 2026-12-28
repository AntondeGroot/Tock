import { describe, expect, it } from 'vitest';
import { BOARD_SIZE, buildBoard, GeomPlayer } from '../geometry/board-geometry';
import { boardFor } from '../geometry/board-for';
import { turnEdge } from './turn-edge';

const createPlayers = (nr: number): GeomPlayer[] =>
  Array.from({ length: nr }, (_, i) => ({ id: String(i), playerInt: i }));

describe('turnEdge', () => {
  it('runs the streak exactly along a diagonal seat’s deck line, end to end', () => {
    const board = buildBoard(createPlayers(8), '0');
    const [start, end] = board.deckSegment('1')!;

    const edge = turnEdge(board, '1', '0', false)!;

    // The streak is drawn from -halfLength to +halfLength along the edge's own x axis; mapped
    // back onto the board, those two points must be the deck line's ends.
    const radians = (edge.angle * Math.PI) / 180;
    const alongEdge = (t: number) => ({
      x: edge.cx + t * Math.cos(radians),
      y: edge.cy + t * Math.sin(radians),
    });
    expect(alongEdge(-edge.halfLength).x).toBeCloseTo(start.x);
    expect(alongEdge(-edge.halfLength).y).toBeCloseTo(start.y);
    expect(alongEdge(edge.halfLength).x).toBeCloseTo(end.x);
    expect(alongEdge(edge.halfLength).y).toBeCloseTo(end.y);
  });

  // On a phone a selected card rises over the middle of the viewer's streak; only a streak as wide
  // as their hand still shows on both sides of it.
  it('is as wide as the board for the viewer, and only the deck line for everyone else', () => {
    const board = buildBoard(createPlayers(4), '0');
    const [start, end] = board.deckSegment('0')!;

    const mine = turnEdge(board, '0', '0', false)!;
    const asSeenByAnother = turnEdge(board, '0', '1', false)!;

    expect(mine.halfLength).toBe(BOARD_SIZE / 2);
    expect(mine.cx).toBeCloseTo((start.x + end.x) / 2); // still centred on the seat
    expect(asSeenByAnother.halfLength).toBeCloseTo(
      Math.hypot(end.x - start.x, end.y - start.y) / 2,
    );
  });

  // A large layout draws the streak in the mouth of the viewer's own prong: any longer and it would
  // run over the tiles on both sides.
  it.each(['round', 'blocks'] as const)(
    'stays between the tiles for the viewer on the large %s board',
    (layout) => {
      const { geometry, largeLayout } = boardFor(createPlayers(4), '0', layout);
      const [start, end] = geometry.deckSegment('0')!;

      const mine = turnEdge(geometry, '0', '0', largeLayout)!;

      expect(largeLayout).toBe(true);
      expect(mine.halfLength).toBeCloseTo(Math.hypot(end.x - start.x, end.y - start.y) / 2);
    },
  );
});
