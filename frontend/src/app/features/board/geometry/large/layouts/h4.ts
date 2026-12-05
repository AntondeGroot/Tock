import type { LargeLayout } from '../large-layouts';

/** 4 players: an H, two prongs up, two down. */
export const H4: LargeLayout = {
  corners: [
    [0, 0],
    [4, 0],
    [4, 5],
    [6, 5],
    [6, 0],
    [10, 0],
    [10, 12],
    [6, 12],
    [6, 7],
    [4, 7],
    [4, 12],
    [0, 12],
  ],
  startOffset: 2,
  nests: [
    [2.5, 2],
    [8.5, 2],
    [7.5, 10],
    [1.5, 10],
  ],
  viewerSeat: 3,
};
