import { Component, input } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { beforeEach, describe, expect, it } from 'vitest';
import { of } from 'rxjs';
import { MovesService } from '../../../api';
import { MoveSelection } from '../selection/move-selection';
import { BoardKeys } from './board-keys';
import { SelectionBrowser } from './selection-browser';
import { SplitBrowser } from './split-browser';

const VIEWER = '1';
const SEVEN = { uuid: 7, suit: 0, value: 7 };
const NEST_PAWN = { id: '1:0', playerId: VIEWER, tileNr: -1 };
const FIRST_PAWN = { id: '1:1', playerId: VIEWER, tileNr: 2 };
const BOARD_PAWN = { id: '1:2', playerId: VIEWER, tileNr: 5 };
const FINISH_PAWN = { id: '1:3', playerId: VIEWER, tileNr: 16 };

/** Just enough of a board to hear the keys. */
@Component({
  imports: [BoardKeys],
  template: `<div [appBoardKeys]="selection()"></div>`,
})
class KeyboardBoard {
  readonly selection = input.required<MoveSelection>();
}

describe('SplitBrowser', () => {
  let selection: MoveSelection;
  let split: SplitBrowser;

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
      pawns: [NEST_PAWN, FIRST_PAWN, BOARD_PAWN, FINISH_PAWN],
      hand: [SEVEN],
      pileUuids: new Set(),
    });
    split = new SplitBrowser(selection);
    selection.chooseCard(SEVEN.uuid, FIRST_PAWN.id);
  });

  // A Seven can't move a pawn out of the nest, and the first pawn can't share with itself. The stop
  // without a second pawn is the way back to playing all seven steps with the first.
  it('steps through the pawns that can share the Seven, then back to no split', () => {
    const stops = [1, 2, 3, 4].map(() => {
      split.stepSecondPawn(1);
      return { secondPawn: selection.pawn2Id(), splitShown: selection.splitVisible() };
    });

    expect(stops).toEqual([
      { secondPawn: BOARD_PAWN.id, splitShown: true },
      { secondPawn: FINISH_PAWN.id, splitShown: true },
      { secondPawn: null, splitShown: false },
      { secondPawn: BOARD_PAWN.id, splitShown: true },
    ]);
    expect(selection.pawn1Id()).toBe(FIRST_PAWN.id);
  });

  // Changing your mind about the first pawn shouldn't cost you the second. Only when both would be
  // the same pawn is there nothing left to split, and that pawn gets the whole Seven.
  it('keeps the second pawn when the first changes, until they are the same pawn', () => {
    const firstPawn = new SelectionBrowser(selection);
    selection.chooseSecondPawn(FINISH_PAWN.id);

    firstPawn.stepPawn(1);
    expect([selection.pawn1Id(), selection.pawn2Id()]).toEqual([BOARD_PAWN.id, FINISH_PAWN.id]);
    expect(selection.splitVisible()).toBe(true);

    firstPawn.stepPawn(1);
    expect([selection.pawn1Id(), selection.pawn2Id()]).toEqual([FINISH_PAWN.id, null]);
    expect(selection.splitVisible()).toBe(false);
    expect(selection.stepsPawn1()).toBe(7);
    expect(selection.cardUuid()).toBe(SEVEN.uuid);
  });

  // The keys only name the first pawn's steps; the second always gets what is left of the seven.
  // One past either end wraps around, as the + and - buttons do.
  it('divides the steps with the number keys and with Shift + left and right', () => {
    const fixture = TestBed.createComponent(KeyboardBoard);
    fixture.componentRef.setInput('selection', selection);
    fixture.detectChanges();
    const stepsAfter = (key: string, shiftKey = false): number[] => {
      document.body.dispatchEvent(new KeyboardEvent('keydown', { key, shiftKey, bubbles: true }));
      return [selection.stepsPawn1(), selection.stepsPawn2()];
    };
    selection.chooseSecondPawn(BOARD_PAWN.id);

    expect(stepsAfter('6')).toEqual([6, 1]);
    expect(stepsAfter('ArrowRight', true)).toEqual([7, 0]);
    expect(stepsAfter('ArrowRight', true)).toEqual([0, 7]);
    expect(stepsAfter('ArrowLeft', true)).toEqual([7, 0]);
    expect(stepsAfter('2', true)).toEqual([2, 5]); // a French keyboard types its digits with Shift
  });

  // The first pawn of a split moves first. From inside the finish it may make room for a stuck
  // pawn; from out on the board it can't, so there the stuck pawn is no use as the second.
  it('offers a stuck pawn as the second only when the first is in the finish too', () => {
    const stuckPawn = { id: '1:0', playerId: VIEWER, tileNr: 19, stuck: true };
    selection.sync({
      version: 2,
      viewerId: VIEWER,
      controllablePlayerIds: [VIEWER],
      seatedPlayerIds: [VIEWER],
      pawns: [stuckPawn, FIRST_PAWN, FINISH_PAWN],
      hand: [SEVEN],
      pileUuids: new Set(),
    });
    const secondPawnsFor = (firstPawnId: string): (string | null)[] => {
      selection.chooseCard(SEVEN.uuid, firstPawnId);
      return [1, 2, 3].map(() => {
        split.stepSecondPawn(1);
        return selection.pawn2Id();
      });
    };

    expect(secondPawnsFor(FIRST_PAWN.id)).toEqual([FINISH_PAWN.id, null, FINISH_PAWN.id]);
    expect(secondPawnsFor(FINISH_PAWN.id)).toEqual([stuckPawn.id, FIRST_PAWN.id, null]);
  });
});
