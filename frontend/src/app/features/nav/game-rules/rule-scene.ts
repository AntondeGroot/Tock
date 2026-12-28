/**
 * The vocabulary of the rule pictograms: a small piece of the board, with pawns standing on it and
 * arrows showing what they do. Positions are in tiles — column 0 is the leftmost, row 0 the road.
 */
export type Side = 'you' | 'other';

export interface Spot {
  col: number;
  row: number;
}
export interface SceneTile extends Spot {
  /** Whose tile it is (nest, start or finish); a tile of the road is nobody's. */
  side?: Side;
}
export interface ScenePawn extends Spot {
  side: Side;
  /** The pawn's number, where the order of moving matters. */
  label?: string;
}
export interface SceneArrow {
  from: Spot;
  to: Spot;
  /** Passes under the tiles rather than over them. */
  under?: boolean;
  /** How many steps it stands for, written inside the bend. */
  steps?: string;
  /** The move is not allowed: a red arrow with a cross on it. */
  forbidden?: boolean;
}
export interface RuleScene {
  tiles: SceneTile[];
  pawns: ScenePawn[];
  arrows: SceneArrow[];
}

export const at = (col: number, row = 0): Spot => ({ col, row });

/** A stretch of `length` tiles to the right of `from`. */
export function tilesFrom(from: Spot, length: number, side?: Side): SceneTile[] {
  return Array.from({ length }, (_, i) => ({ col: from.col + i, row: from.row, side }));
}

/** The four tiles of a nest, `corner` being the top left one. */
export function nest(corner: Spot, side: Side): SceneTile[] {
  return [corner, at(corner.col, corner.row + 1)].flatMap((left) => tilesFrom(left, 2, side));
}
