import type { LargeLayout } from '../large-layouts';

/** 5 players: three prongs down the left, two down the right. */
export const COMB_5: LargeLayout = {
  corners: [
    [0, 16],
    [0, 12],
    [5, 12],
    [5, 10],
    [0, 10],
    [0, 6],
    [5, 6],
    [5, 4],
    [0, 4],
    [0, 0],
    [11, 0],
    [11, 5],
    [8, 5],
    [8, 11],
    [11, 11],
    [11, 16],
  ],
  startOffset: 2,
  nests: [
    [2, 13.5],
    [2, 7.5],
    [2, 1.5],
    [9, 3.5],
    [9, 13.5],
  ],
  viewerSeat: 0,
};
