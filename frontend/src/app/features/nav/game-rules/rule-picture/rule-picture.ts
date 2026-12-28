import { Component, computed, input } from '@angular/core';
import { RuleScene, SceneArrow, Spot } from '../rule-scene';

const TILE = 20; // from one tile's centre to the next, in viewBox units
const LEFT = 14; // centre of column 0
const ROAD = 50; // centre of row 0
const PAWN_HEIGHT = 22;
const TILE_EDGE = 10;
const WIDTH = 188; // nine tiles, and a margin
const PICTURE_TOP = -6;
const ROAD_ONLY_HEIGHT = 72;
const FULL_HEIGHT = 106; // with room below the road

const x = (spot: Spot): number => LEFT + spot.col * TILE;
const y = (spot: Spot): number => ROAD + spot.row * TILE;

/** An arrow as drawn: a bend from tile to tile, its head, and where its number or cross goes. */
function drawn(arrow: SceneArrow, hasPawn: (spot: Spot) => boolean) {
  const side = arrow.under ? 1 : -1;
  // Over the road an arrow clears the head of a pawn standing there; under it, just the tile.
  const clear = (spot: Spot) =>
    y(spot) + side * (!arrow.under && hasPawn(spot) ? PAWN_HEIGHT : TILE_EDGE);
  const start = { x: x(arrow.from), y: clear(arrow.from) };
  const end = { x: x(arrow.to), y: clear(arrow.to) + side * 3 };
  const width = Math.abs(end.x - start.x);
  const bend = {
    x: (start.x + end.x) / 2,
    y: Math.max(end.y + side * Math.min(18 + width / 4, arrow.under ? 26 : 42), -14),
  };
  const middle = { x: bend.x, y: (start.y + 2 * bend.y + end.y) / 4 };
  return {
    line: `M ${start.x} ${start.y} Q ${bend.x} ${bend.y} ${end.x} ${end.y}`,
    head: `translate(${end.x} ${end.y}) rotate(${degrees(end.y - bend.y, end.x - bend.x)})`,
    middle,
    stepsY: middle.y + (arrow.under ? 15 : -4), // on the outside of the bend
    steps: arrow.steps,
    forbidden: arrow.forbidden ?? false,
  };
}

const degrees = (dy: number, dx: number): number => (Math.atan2(dy, dx) * 180) / Math.PI;

/**
 * One rule of the game as a pictogram. Decorative to a screen reader: the caption beside it says
 * the same in words.
 */
@Component({
  selector: 'app-rule-picture',
  templateUrl: './rule-picture.html',
  styleUrl: './rule-picture.scss',
})
export class RulePicture {
  readonly scene = input.required<RuleScene>();

  protected readonly tiles = computed(() =>
    this.scene().tiles.map((tile) => ({ x: x(tile), y: y(tile), side: tile.side ?? 'road' })),
  );
  protected readonly pawns = computed(() =>
    this.scene().pawns.map((pawn) => ({ ...pawn, place: `translate(${x(pawn)} ${y(pawn)})` })),
  );
  protected readonly arrows = computed(() => {
    const { arrows, pawns } = this.scene();
    const pawnAt = (s: Spot) => pawns.some((p) => p.col === s.col && p.row === s.row);
    return arrows.map((arrow) => drawn(arrow, pawnAt));
  });
  /** Cut off below the road when nothing is drawn there, to keep the list of rules short. */
  protected readonly viewBox = computed(() => {
    const { arrows, pawns, tiles } = this.scene();
    const usesRoomBelow =
      arrows.some((a) => a.under) || pawns.some((p) => p.label) || tiles.some((t) => t.row > 0);
    return `0 ${PICTURE_TOP} ${WIDTH} ${usesRoomBelow ? FULL_HEIGHT : ROAD_ONLY_HEIGHT}`;
  });
}
