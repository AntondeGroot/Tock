import { DEFAULT_LAYOUT, Pos, TableLayout } from 'ng-card-table';

/**
 * Where the hand, pile and deck lie, in the card layer's %-space (100% = the board's width, along
 * both axes). The usual board keeps the library's default: the pile in the middle of the cross,
 * the hand below it.
 *
 * A large layout has track in its middle and is taller than wide. Its hand goes below the board,
 * and the pile and deck move into the same row, left of the hand, where they cover no tile.
 */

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
/** The library's pile centre (its deck's spot): a pile card's place is given relative to it. */
const DEFAULT_PILE = DEFAULT_LAYOUT.deck(0, 1);
/** The library's spacing between hand cards. */
const DEFAULT_SPACING = DEFAULT_LAYOUT.hand(1, 2).x - DEFAULT_LAYOUT.hand(0, 2).x;

/**
 * @param boardAspect the large layout's height over its width, or undefined on the usual board.
 */
export function tableLayout(boardAspect: () => number | undefined): TableLayout {
  const row = () => handRow(boardAspect()!);
  return {
    hand: (index, count) =>
      boardAspect() === undefined
        ? DEFAULT_LAYOUT.hand(index, count)
        : handSlot(index, count, row()),
    pile: (index, count) => {
      const pos = DEFAULT_LAYOUT.pile(index, count);
      if (boardAspect() === undefined) return pos;
      const x = PILE_X + pos.x - DEFAULT_PILE.x;
      return { ...pos, x, y: row() + pos.y - DEFAULT_PILE.y, rot: pileTilt(index) };
    },
    deck: () =>
      boardAspect() === undefined
        ? DEFAULT_LAYOUT.deck(0, 1)
        : { ...DEFAULT_PILE, x: PILE_X, y: row() },
  };
}

/** The height of a large layout's hand row, in the card layer's %-space. */
const handRow = (boardAspect: number) => boardAspect * 100 + HAND_BELOW_BOARD;

/** Where a large layout's pile lies — the spot its slot is drawn on — in the card layer's %-space. */
export function pileSpot(boardAspect: number): { x: number; y: number } {
  return { x: PILE_X, y: handRow(boardAspect) };
}

/** A pile card's slight turn, different from the cards just under it: so the earlier plays peek out. */
function pileTilt(index: number): number {
  return ((index * 7) % 13) - 6;
}

/** The `index`-th of `count` hand cards, spread evenly right of the pile, never overlapping. */
function handSlot(index: number, count: number, y: number): Pos {
  const first = HAND_FROM + CARD_WIDTH / 2;
  const last = HAND_TO - CARD_WIDTH / 2;
  const spacing = count > 1 ? Math.min(DEFAULT_SPACING, (last - first) / (count - 1)) : 0;
  const middle = (first + last) / 2;
  return { x: middle + (index - (count - 1) / 2) * spacing, y, rot: 0, scale: 1 };
}
