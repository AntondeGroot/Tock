import type { LargeLayout } from '../large-layouts';

/** 6 players: three prongs down each side. */
export const COMB_6: LargeLayout = {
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
    [12, 0],
    [12, 4],
    [7, 4],
    [7, 6],
    [12, 6],
    [12, 10],
    [7, 10],
    [7, 12],
    [12, 12],
    [12, 16],
  ],
  startOffset: 2,
  nests: [
    [2, 13.5],
    [2, 7.5],
    [2, 1.5],
    [10, 2.5],
    [10, 8.5],
    [10, 14.5],
  ],
  viewerSeat: 0,
};
