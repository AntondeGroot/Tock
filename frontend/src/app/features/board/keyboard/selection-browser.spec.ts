import { beforeEach, describe, expect, it } from 'vitest';
import { of } from 'rxjs';
import { MovesService } from '../../../api';
import { MoveSelection } from '../selection/move-selection';
import { SelectionBrowser } from './selection-browser';

const VIEWER = '1';
const FIVE = { uuid: 5, suit: 0, value: 5 };
const KING = { uuid: 13, suit: 0, value: 13 };
const NINE = { uuid: 9, suit: 0, value: 9 };
const NEST_PAWN = { id: '1:0', playerId: VIEWER, tileNr: -1 };
const SECOND_NEST_PAWN = { id: '1:1', playerId: VIEWER, tileNr: -2 };
const BOARD_PAWN = { id: '1:2', playerId: VIEWER, tileNr: 4 };
const THIRD_NEST_PAWN = { id: '1:3', playerId: VIEWER, tileNr: -3 };

describe('SelectionBrowser', () => {
  let selection: MoveSelection;
  let browser: SelectionBrowser;

  beforeEach(() => {
    selection = new MoveSelection(
      { checkMove: () => of({ tiles: [] }) } as unknown as MovesService,
      { sessionId: 's1', playerId: VIEWER },
      () => undefined,
      () => undefined,
    );
    selection.sync({
      version: 1,
      viewerId: VIEWER,
      controllablePlayerIds: [VIEWER],
      seatedPlayerIds: [VIEWER],
      pawns: [NEST_PAWN, SECOND_NEST_PAWN, BOARD_PAWN, THIRD_NEST_PAWN],
      hand: [FIVE, KING, NINE],
      pileUuids: new Set(),
    });
    browser = new SelectionBrowser(selection);
  });

  // A King picks a pawn in the nest. A player who only passes it on the way to another card did not
  // ask for that, so the pawn they had chosen comes back.
  it('brings the chosen pawn back after stepping past a King', () => {
    selection.chooseCard(FIVE.uuid, BOARD_PAWN.id);

    browser.stepCard(1);
    expect(selection.cardUuid()).toBe(KING.uuid);
    expect(selection.pawn1Id()).toBe(NEST_PAWN.id);

    browser.stepCard(1);
    expect(selection.cardUuid()).toBe(NINE.uuid);
    expect(selection.pawn1Id()).toBe(BOARD_PAWN.id);
  });

  // It makes no difference which pawn leaves the nest, so stepping through all of them would only
  // cost key presses: one stands for the rest.
  it('stops at the nest only once, however many pawns are in it', () => {
    const stops = [1, 2, 3].map(() => {
      browser.stepPawn(1);
      return selection.pawn1Id();
    });

    expect(stops).toEqual([NEST_PAWN.id, BOARD_PAWN.id, NEST_PAWN.id]);
  });
});
