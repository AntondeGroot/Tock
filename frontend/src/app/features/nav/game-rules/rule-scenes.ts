import { RuleScene, at, nest, tilesFrom } from './rule-scene';

/**
 * What each rule looks like on the board, on a stretch nine tiles wide. Your pawns are blue,
 * another player's are red.
 */

const enterBoard: RuleScene = {
  tiles: [...nest(at(0, -1), 'you'), ...tilesFrom(at(4), 1, 'you'), ...tilesFrom(at(5), 4)],
  pawns: [{ ...at(1), side: 'you' }],
  arrows: [{ from: at(1), to: at(4) }],
};

/** From the start tile, four back lands just before your own finish. */
const four: RuleScene = {
  tiles: [
    ...tilesFrom(at(0), 6),
    ...tilesFrom(at(6), 1, 'you'),
    ...tilesFrom(at(7), 2),
    { ...at(5, 1), side: 'you' },
    { ...at(5, 2), side: 'you' },
  ],
  pawns: [{ ...at(6), side: 'you' }],
  arrows: [{ from: at(6), to: at(2), steps: '4' }],
};

const seven: RuleScene = {
  tiles: tilesFrom(at(0), 9),
  pawns: [
    { ...at(0), side: 'you', label: '1' },
    { ...at(4), side: 'you', label: '2' },
  ],
  arrows: [
    { from: at(0), to: at(3), steps: '3' },
    { from: at(4), to: at(8), steps: '4' },
  ],
};

const jack: RuleScene = {
  tiles: tilesFrom(at(0), 9),
  pawns: [
    { ...at(2), side: 'you' },
    { ...at(6), side: 'other' },
  ],
  arrows: [
    { from: at(2), to: at(6) },
    { from: at(6), to: at(2), under: true },
  ],
};

const startBlocks: RuleScene = {
  tiles: [...tilesFrom(at(0), 4), ...tilesFrom(at(4), 1, 'other'), ...tilesFrom(at(5), 4)],
  pawns: [
    { ...at(1), side: 'you' },
    { ...at(4), side: 'other' },
  ],
  arrows: [{ from: at(1), to: at(7), forbidden: true }],
};

const finishNoPassing: RuleScene = {
  tiles: [...tilesFrom(at(0), 5), ...tilesFrom(at(5), 4, 'you')],
  pawns: [
    { ...at(3), side: 'you' },
    { ...at(6), side: 'you' },
  ],
  arrows: [{ from: at(3), to: at(8), forbidden: true }],
};

const bounceBack: RuleScene = {
  tiles: finishNoPassing.tiles,
  pawns: [{ ...at(4), side: 'you' }],
  arrows: [
    { from: at(4), to: at(8), steps: '4' },
    { from: at(8), to: at(6), steps: '2', under: true },
  ],
};

const exactMoves: RuleScene = {
  ...bounceBack,
  arrows: [bounceBack.arrows[0], { from: at(8), to: at(6), under: true, forbidden: true }],
};

export const RULE_SCENES = {
  enterBoard,
  four,
  seven,
  jack,
  startBlocks,
  finishNoPassing,
  bounceBack,
  exactMoves,
};
