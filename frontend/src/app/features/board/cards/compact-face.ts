/**
 * The large board's compact card face: only the rank and one suit symbol, both large, on a smaller
 * card — easier to read for weaker eyes than a corner index and a full picture.
 */
export interface CompactFace {
  rank: string;
  suit: string;
  /** Hearts and diamonds print red. */
  red: boolean;
}

/** The card sprite's rows, which the game's suit numbers follow: clubs, diamonds, hearts, spades. */
const SUITS = ['♣', '♦', '♥', '♠'];
/** Card values run from 1 (Ace) to 13 (King). */
const RANKS: Record<number, string> = { 1: 'A', 11: 'J', 12: 'Q', 13: 'K' };
/** Shown as text, not as a colour emoji: a text-style variation selector after the symbol. */
const AS_TEXT = '\uFE0E';

export function compactFace(card: { suit: number; value: number }): CompactFace {
  return {
    rank: RANKS[card.value] ?? String(card.value),
    suit: (SUITS[card.suit] ?? '') + AS_TEXT,
    red: card.suit === 1 || card.suit === 2,
  };
}
