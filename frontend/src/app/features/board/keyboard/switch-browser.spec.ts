import { beforeEach, describe, expect, it } from 'vitest';
import { of } from 'rxjs';
import { MovesService } from '../../../api';
import { MoveSelection } from '../selection/move-selection';
import { SelectionBrowser } from './selection-browser';
import { SwitchBrowser } from './switch-browser';

const VIEWER = '1';
const JACK = { uuid: 11, suit: 0, value: 11 };
const OWN_PAWN = { id: '1:0', playerId: VIEWER, tileNr: 3 };
const OTHER_OWN_PAWN = { id: '1:1', playerId: VIEWER, tileNr: 5 };

describe('SwitchBrowser', () => {
  let selection: MoveSelection;
  let switching: SwitchBrowser;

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
      seatedPlayerIds: [VIEWER, '2', '3', '4', '5'],
      pawns: [
        OWN_PAWN,
        OTHER_OWN_PAWN,
        { id: '2:0', playerId: '2', tileNr: -1 },
        { id: '2:1', playerId: '2', tileNr: 6 },
        { id: '2:2', playerId: '2', tileNr: 9 },
        { id: '3:0', playerId: '3', tileNr: 0, onOwnStart: true },
        { id: '4:0', playerId: '4', tileNr: 16 },
        { id: '5:0', playerId: '5', tileNr: 0 }, // on somebody else's start tile: fair game
      ],
      hand: [JACK],
      pileUuids: new Set(),
    });
    switching = new SwitchBrowser(selection);
    selection.chooseCard(JACK.uuid, OWN_PAWN.id);
  });

  // The server refuses a switch with a pawn in the nest, in the finish or on its own start tile. A
  // player who has no other pawn is passed over, so every stop is a switch that can be played.
  it('steps only to players with a pawn the Jack can reach', () => {
    const targets = [1, 2, 3].map(() => {
      switching.stepPlayer(1);
      return selection.pawn2Id();
    });

    expect(targets).toEqual(['2:1', '5:0', '2:1']);
    expect(selection.pawn1Id()).toBe(OWN_PAWN.id);
  });

  // Up and down choose among one player's pawns; only left and right move on to somebody else. So
  // after the last pawn comes that player's first again, not the next player's.
  it("steps through one player's pawns without moving on to the next player", () => {
    switching.stepPlayer(1);
    expect(selection.pawn2Id()).toBe('2:1');

    const targets = [1, 2, 3].map(() => {
      switching.stepPawn(1);
      return selection.pawn2Id();
    });

    expect(targets).toEqual(['2:2', '2:1', '2:2']);
  });

  // The two pawns can be picked in either order: changing your mind about your own pawn does not
  // cost you the target you already found.
  it('keeps the target when you step to another pawn of your own', () => {
    switching.stepPlayer(1);
    switching.stepPawn(1);

    new SelectionBrowser(selection).stepPawn(1);

    expect(selection.pawn1Id()).toBe(OTHER_OWN_PAWN.id);
    expect(selection.pawn2Id()).toBe('2:2');
    expect(selection.cardValue()).toBe(JACK.value);
  });
});
