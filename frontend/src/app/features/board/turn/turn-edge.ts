import { BOARD_SIZE, BoardGeometry } from '../geometry/board-geometry';

/**
 * The straight edge of the player on turn, as the frame the turn streak is drawn in: the edge's
 * middle, its direction and half its length. Drawing in that frame keeps the streak's stretch and
 * glow running ALONG the edge on a diagonal seat too, instead of skewing in screen x/y.
 */
export interface TurnEdge {
  playerId: string;
  cx: number;
  cy: number;
  /** Direction of the edge, in degrees (SVG rotate). */
  angle: number;
  halfLength: number;
}

/**
 * The edge the turn streak lies on: the player's card-deck line, where their hand fans out. For the
 * viewer it runs on to the full width of the board, about as wide as their own hand: on a phone a
 * selected card rises over the middle, and a streak as short as the deck line would vanish under it.
 * Not on a large layout: there the streak lies between the tiles, clear of the hand.
 */
export function turnEdge(
  g: BoardGeometry,
  playerId: string,
  viewerId: string | null,
  largeLayout: boolean,
): TurnEdge | undefined {
  const segment = g.deckSegment(playerId);
  if (!segment) return undefined;
  const [start, end] = segment;
  const dx = end.x - start.x;
  const dy = end.y - start.y;
  const boardWide = playerId === viewerId && !largeLayout;
  return {
    playerId,
    cx: (start.x + end.x) / 2,
    cy: (start.y + end.y) / 2,
    angle: (Math.atan2(dy, dx) * 180) / Math.PI,
    halfLength: boardWide ? BOARD_SIZE / 2 : Math.hypot(dx, dy) / 2,
  };
}
