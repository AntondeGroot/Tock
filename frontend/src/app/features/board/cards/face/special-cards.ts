import { TranslationKey } from '../../../../i18n/keys';

// Cards that do something special (Ace, Four, Seven, Jack, Queen, King): they get a gold highlight
// in the hand and a hint/suggestion when hovered or selected (ported from the GWT GameBoardView).
const SPECIAL_CARD_VALUES = new Set([1, 4, 7, 11, 12, 13]);
/**
 * On the large board a card shows what it does (compact-face.ts), and the Queen there is simply 12:
 * a number of steps like any other, nothing to point out or explain.
 */
const PLAIN_ON_LARGE_BOARD = new Set([12]);

const HINT_KEYS: Record<number, TranslationKey> = {
  1: 'hintAce',
  4: 'hintFour',
  7: 'hintSeven',
  11: 'hintJack',
  12: 'hintQueen',
  13: 'hintKing',
};

/** Whether a card value is "special" — gets the gold highlight in the hand and a hint. */
export function isSpecialCard(value: number, largeBoard = false): boolean {
  return SPECIAL_CARD_VALUES.has(value) && !(largeBoard && PLAIN_ON_LARGE_BOARD.has(value));
}

/** The i18n hint key for a special card value, or undefined for a plain card (no hint). */
export function hintKeyFor(
  value: number | null | undefined,
  largeBoard = false,
): TranslationKey | undefined {
  return value == null || !isSpecialCard(value, largeBoard) ? undefined : HINT_KEYS[value];
}

/** The special cards on the board as it is drawn now: the usual board, or the large one. */
export class SpecialCards {
  constructor(private readonly largeBoard: () => boolean) {}

  /** For the card layer, which calls it per card: whether that card gets the gold highlight. */
  readonly isSpecial = (value: number): boolean => isSpecialCard(value, this.largeBoard());

  /** The hint for a card the player is eyeing, or undefined for a plain card. */
  hintKey(value: number | null | undefined): TranslationKey | undefined {
    return hintKeyFor(value, this.largeBoard());
  }
}
