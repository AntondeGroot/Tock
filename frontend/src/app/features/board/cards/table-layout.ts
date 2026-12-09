import { DEFAULT_LAYOUT, Pos, TableLayout } from 'ng-card-table';

/**
 * Where the hand, pile and deck lie, in the card layer's %-space (100% = the board's width, along
 * both axes). The usual board keeps the library's default: the pile in the middle of the cross,
 * the hand below it.
 *
 * A large layout's hand goes below the board. The large round table keeps its middle free, and
 * its pile and deck lie there as on the cross. A block layout has track in its middle, so its pile
 * and deck move into the hand's row, left of the hand, where they cover no tile.
 */

/** A large layout, as the card layer needs to know it. */
export interface LargeTable {
  /** The board's height over its width. */
  aspect: number;
  /**
   * Where the pile lies when the board's middle is free, and how wide the pile's frame may be
   * there, in the card layer's %-space.
   */
  middle?: { x: number; y: number; room: number };
}

/** A compact hand card's width, as a share of the board's width (board.scss: --ct-card-width). */
const CARD_WIDTH = 12.5;
/**
 * How far below the board's top edge the middle of the hand row sits, beyond the board's own
 * height: half a card down, and room above it for a selected card to rise. Keep in step with
 * --hand-strip in board.scss, which ends where the cards do.
 */
const HAND_BELOW_BOARD = 13;
/** The pile's spot in the hand row, from the left edge: room for a card at pile size. */
const PILE_X = 8;
/** The share of the width the hand may spread over: right of the pile, to the edge. */
const HAND_FROM = 15;
const HAND_TO = 99;
/** A pile card in a large layout's free middle: as large as a hand card, if there is room. */
const MIDDLE_PILE_SCALE = 1;
/** The pile's frame per unit of scale, in the card layer's %-space (board.scss: .pile-slot). */
const FRAME_WIDTH_PER_SCALE = 20;
/** Where the hand may start with no pile in its row: the whole width, but for a sliver. */
const HAND_FROM_ALONE = 1;
/** The library's pile centre (its deck's spot): a pile card's place is given relative to it. */
const DEFAULT_PILE = DEFAULT_LAYOUT.deck(0, 1);
/** The library's spacing between hand cards. */
const DEFAULT_SPACING = DEFAULT_LAYOUT.hand(1, 2).x - DEFAULT_LAYOUT.hand(0, 2).x;

/**
 * @param large the large layout, or undefined on the usual board.
 */
export function tableLayout(large: () => LargeTable | undefined): TableLayout {
  return {
    hand: (index, count) => {
      const table = large();
      if (table === undefined) return DEFAULT_LAYOUT.hand(index, count);
      const from = table.middle ? HAND_FROM_ALONE : HAND_FROM;
      return handSlot(index, count, handRow(table.aspect), from);
    },
    pile: (index, count) => {
      const pos = DEFAULT_LAYOUT.pile(index, count);
      const table = large();
      if (table === undefined) return pos;
      const spot = pileSpot(table);
      return {
        ...pos,
        x: spot.x + pos.x - DEFAULT_PILE.x,
        y: spot.y + pos.y - DEFAULT_PILE.y,
        rot: pileTilt(index),
        scale: spot.scale,
      };
    },
    deck: () => {
      const table = large();
      return table === undefined
        ? DEFAULT_LAYOUT.deck(0, 1)
        : { ...DEFAULT_PILE, ...pileSpot(table) };
    },
  };
}

/** The height of a large layout's hand row, in the card layer's %-space. */
const handRow = (boardAspect: number) => boardAspect * 100 + HAND_BELOW_BOARD;

/**
 * Where a large layout's pile lies — the spot its slot is drawn on — in the card layer's %-space,
 * and how large its cards are drawn: in the board's middle when that is free, at full size if
 * its frame fits there and as large as it fits if not; else at the start of the hand's row, at the
 * library's pile size.
 */
export function pileSpot(table: LargeTable): { x: number; y: number; scale: number } {
  const middle = table.middle;
  if (!middle) return { x: PILE_X, y: handRow(table.aspect), scale: DEFAULT_PILE.scale ?? 1 };
  const fits = middle.room / FRAME_WIDTH_PER_SCALE;
  return { x: middle.x, y: middle.y, scale: Math.min(MIDDLE_PILE_SCALE, fits) };
}

/** A pile card's slight turn, different from the cards just under it: so the earlier plays peek out. */
function pileTilt(index: number): number {
  return ((index * 7) % 13) - 6;
}

/** The `index`-th of `count` hand cards, spread evenly from `from` on, never overlapping. */
function handSlot(index: number, count: number, y: number, from: number): Pos {
  const first = from + CARD_WIDTH / 2;
  const last = HAND_TO - CARD_WIDTH / 2;
  const spacing = count > 1 ? Math.min(DEFAULT_SPACING, (last - first) / (count - 1)) : 0;
  const middle = (first + last) / 2;
  return { x: middle + (index - (count - 1) / 2) * spacing, y, rot: 0, scale: 1 };
}
