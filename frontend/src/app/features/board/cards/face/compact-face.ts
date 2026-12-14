/**
 * The large board's compact card face, for weaker eyes and for players who don't know the court
 * cards: what the card does, as large as the card allows, and no suit. A card that moves a pawn
 * shows its number of steps (the Queen 12), the Four as −4, as it moves back; the Seven, which may
 * be split over two pawns, two pawns under its 7; the Jack, which swaps two pawns, two arrows
 * chasing each other; the King, which brings a pawn onto the board, a gold star. The Ace does
 * either: the King's star above a 1.
 */
export type CompactFace =
  | { kind: 'number'; text: string }
  | { kind: 'swap' }
  | { kind: 'star' }
  | { kind: 'starOrOne' }
  | { kind: 'split' };

/** Card values run from 1 (Ace) to 13 (King). */
const ACE = 1;
const FOUR = 4;
const SEVEN = 7;
/** The minus sign, wider than a hyphen: it reads as part of the number. */
const MINUS = '\u2212';
const JACK = 11;
const KING = 13;

export function compactFace(card: { value: number }): CompactFace {
  if (card.value === ACE) return { kind: 'starOrOne' };
  if (card.value === FOUR) return { kind: 'number', text: MINUS + '4' };
  if (card.value === SEVEN) return { kind: 'split' };
  if (card.value === JACK) return { kind: 'swap' };
  if (card.value === KING) return { kind: 'star' };
  return { kind: 'number', text: String(card.value) };
}
