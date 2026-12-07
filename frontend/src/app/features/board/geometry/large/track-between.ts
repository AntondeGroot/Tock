import { Pt, Tile, TileRef } from '../board-geometry';

/**
 * The tiles between two track tiles, the short way round the loop: a move never goes further than
 * one section between two waypoints, and the loop is at least four sections long.
 */
export function trackBetween(track: Tile[], from: TileRef, to: TileRef): Pt[] {
  const indexOf = (ref: TileRef) =>
    track.findIndex((t) => t.playerId === ref.playerId && t.tileNr === ref.tileNr);
  const [i, j] = [indexOf(from), indexOf(to)];
  if (i < 0 || j < 0) return [];
  const n = track.length;
  const ahead = (j - i + n) % n;
  const [step, count] = ahead <= n - ahead ? [1, ahead] : [-1, n - ahead];
  return Array.from({ length: Math.max(0, count - 1) }, (_, k) => {
    const t = track[(i + step * (k + 1) + n) % n];
    return { x: t.x, y: t.y };
  });
}
