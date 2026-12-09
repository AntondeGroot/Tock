import { computed } from '@angular/core';
import { GameStatePush } from '../../api';
import { projectNestDiscs } from './board-view';
import { BOARD_SIZE } from './geometry/board-geometry';
import { LargeLayoutChoice, boardFor } from './geometry/board-for';
import { LargeTable } from './cards/table-layout';

/**
 * Which board the viewer sees, and what follows from it: the round table, or — with a large board
 * chosen — the large round table or a block layout. Derived from the game state and the setting as
 * they change.
 */
export class BoardChoice {
  private readonly chosen = computed(() => {
    const s = this.state();
    if (!s?.players || !this.viewerId) return undefined;
    const seats = s.players.map((p) => ({ id: p.id, playerInt: p.playerInt! }));
    return boardFor(seats, this.viewerId, this.large());
  });

  readonly geometry = computed(() => this.chosen()?.geometry);
  /** The spacing between neighbouring tiles, in board units. */
  readonly cell = computed(() => this.geometry()?.cellDistance ?? 0);
  /** The board's height in board units: its width is always BOARD_SIZE, a large layout is taller. */
  readonly height = computed(() => this.geometry()?.height ?? BOARD_SIZE);

  /** On a large layout, the round disc under each player's nest. */
  readonly nestDiscs = computed(() => {
    const chosen = this.chosen();
    const players = this.state()?.players;
    return chosen?.largeLayout && players ? projectNestDiscs(chosen.geometry, players) : [];
  });

  /**
   * A large layout, as the cards need it: its height over its width, for the hand row below it,
   * and its free middle, if it has one, for the pile — in the card layer's %-space (100 = width).
   */
  readonly largeTable = computed((): LargeTable | undefined => {
    if (!this.large()) return undefined;
    const chosen = this.chosen();
    if (!chosen?.largeLayout) return undefined;
    const { height, middle, middleRoom } = chosen.geometry;
    const toPercent = 100 / BOARD_SIZE;
    return {
      aspect: height / BOARD_SIZE,
      middle: middle && {
        x: middle.x * toPercent,
        y: middle.y * toPercent,
        room: (middleRoom ?? 0) * toPercent,
      },
    };
  });

  constructor(
    private readonly state: () => GameStatePush | undefined,
    private readonly viewerId: string | null,
    private readonly large: () => LargeLayoutChoice | undefined,
  ) {}
}
