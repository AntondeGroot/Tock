import { Pt } from '../board-geometry';

/** A nest's four holes round its middle, in grid steps: a round nest of 1.9 tiles across. */
export const NEST_HOLES: Pt[] = [
  { x: -0.4, y: -0.4 },
  { x: 0.4, y: -0.4 },
  { x: -0.4, y: 0.4 },
  { x: 0.4, y: 0.4 },
];
