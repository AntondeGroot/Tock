import { beforeEach, describe, expect, it } from 'vitest';
import { Observable, of, Subject } from 'rxjs';
import { Card as CardModel, MoveRequest, MovesService, TestMoveResponse } from '../../../api';
import { TranslationKey } from '../../../i18n/translations';
import { MoveSelection, SelectableState } from './move-selection';

const SESSION = { sessionId: 's1', playerId: '1' };
const VIEWER = '1';
const PAWN_KEY = '1:0';
const FIVE: CardModel = { uuid: 5, suit: 0, value: 5 };
const SEVEN: CardModel = { uuid: 7, suit: 0, value: 7 };
const JACK: CardModel = { uuid: 11, suit: 0, value: 11 };

/** Records every move check so a test can count how often the board asked the server. */
class FakeMovesService {
  readonly sent: MoveRequest[] = [];
  /** What the next checks are answered with: at once, and no recommended steps, unless changed. */
  answer: Observable<TestMoveResponse> = of({ tiles: [] });

  checkMove(
    _sessionId: string,
    _playerId: string,
    move: MoveRequest,
  ): Observable<TestMoveResponse> {
    this.sent.push(move);
    return this.answer;
  }
}

describe('MoveSelection', () => {
  let moves: FakeMovesService;
  let selection: MoveSelection;
  /** The messages the selection showed the viewer. */
  let notices: TranslationKey[];

  beforeEach(() => {
    moves = new FakeMovesService();
    notices = [];
    selection = new MoveSelection(
      moves as unknown as MovesService,
      SESSION,
      (id) => {
        const [playerId, pawnNr] = id.split(':');
        return { pawnId: { playerId, pawnNr: Number(pawnNr) } };
      },
      (message) => notices.push(message),
    );
  });

  /** One push: the viewer holding a five, with their only pawn standing on `tileNr`. */
  const pushWithPawnOn = (tileNr: number, version = 1): SelectableState => ({
    version,
    viewerId: VIEWER,
    controllablePlayerIds: [VIEWER],
    seatedPlayerIds: [VIEWER],
    pawns: [{ id: PAWN_KEY, playerId: VIEWER, tileNr }],
    hand: [FIVE],
    pileUuids: new Set<number>(),
  });

  // A preview describes where the move lands FROM the pawn's current tile. Anything that moves that
  // pawn while the selection stands — an opponent's Jack switch, or the pawn being captured and
  // sent home — invalidates it, so the pulsing tiles must be recomputed against the new position
  // rather than left describing a move from a tile the pawn has left.
  it('re-previews the selected move when a push moves the board under it', () => {
    selection.sync(pushWithPawnOn(3, 1));
    selection.selectCard(FIVE.uuid);
    selection.selectPawn(PAWN_KEY);
    expect(moves.sent).toHaveLength(1); // the preview for the move as selected

    selection.sync(pushWithPawnOn(9, 2)); // an opponent moved the pawn out from under the selection

    expect(moves.sent).toHaveLength(2);
  });

  // sync() runs off an effect that re-fires on more than just new pushes (the hand, the pile and
  // the controllable players all feed it), and a reconnect re-delivers the snapshot it already has.
  // The version is what says the board actually moved, so re-runs at the same version must stay
  // silent — otherwise a standing selection trickles check requests at the server for nothing.
  it('does not re-preview when the same version arrives again', () => {
    selection.sync(pushWithPawnOn(3, 1));
    selection.selectCard(FIVE.uuid);
    selection.selectPawn(PAWN_KEY);
    expect(moves.sent).toHaveLength(1);

    selection.sync(pushWithPawnOn(3, 1)); // the same board, re-delivered
    selection.sync(pushWithPawnOn(3, 1));

    expect(moves.sent).toHaveLength(1);
  });

  /**
   * The viewer holding `hand`, with two pawns and an opponent on the board, by default out of
   * range: for that the server recommends no steps, as the fake one does.
   */
  const pushWithOpponent = (hand: CardModel[], opponentTile = 14): void =>
    selection.sync({
      ...pushWithPawnOn(2),
      seatedPlayerIds: [VIEWER, '2'],
      pawns: [
        { id: PAWN_KEY, playerId: VIEWER, tileNr: 2 },
        { id: '1:1', playerId: VIEWER, tileNr: 4 },
        { id: '2:0', playerId: '2', tileNr: opponentTile },
      ],
      hand,
    });

  /** That same board, with the Seven picked and split over both pawns. */
  const splitSevenWithOpponent = (hand: CardModel[], opponentTile?: number): void => {
    pushWithOpponent(hand, opponentTile);
    selection.selectCard(SEVEN.uuid);
    selection.selectPawn(PAWN_KEY);
    selection.selectPawn('1:1');
    expect(selection.splitVisible()).toBe(true);
  };

  it('picks the Jack when an opponent is clicked that no split can capture', () => {
    splitSevenWithOpponent([SEVEN, JACK]);

    selection.selectPawn('2:0');

    // The server was asked about a capture first; only its "no" makes this a switch.
    expect(moves.sent.map((m) => m.targetPawnId)).toContainEqual({ playerId: '2', pawnNr: 0 });
    expect(selection.cardUuid()).toBe(JACK.uuid);
    expect(selection.pawn2Id()).toBe('2:0');
  });

  it('keeps the split when an opponent is clicked that it cannot capture, without a Jack', () => {
    splitSevenWithOpponent([SEVEN, FIVE]);
    selection.setStepsPawn1('2'); // the player's own division, not the default

    selection.selectPawn('2:0');

    expect(moves.sent.map((m) => m.targetPawnId)).toContainEqual({ playerId: '2', pawnNr: 0 });
    expect(selection.cardUuid()).toBe(SEVEN.uuid);
    expect([selection.pawn1Id(), selection.pawn2Id()]).toEqual([PAWN_KEY, '1:1']);
    expect([selection.stepsPawn1(), selection.stepsPawn2()].map(Number)).toEqual([2, 5]);
  });

  // A Seven the player never clicked is let go of as soon as the pawns no longer call for it, so an
  // opponent's pawn could take the whole split with it.
  it('keeps the split when the Seven was picked by clicking two own pawns', () => {
    pushWithOpponent([SEVEN, FIVE]);
    selection.selectPawn(PAWN_KEY);
    selection.selectPawn('1:1');
    expect(selection.cardUuid()).toBe(SEVEN.uuid); // picked by the game
    selection.setStepsPawn1('2');

    selection.selectPawn('2:0');

    expect(selection.cardUuid()).toBe(SEVEN.uuid);
    expect([selection.pawn1Id(), selection.pawn2Id()]).toEqual([PAWN_KEY, '1:1']);
    expect([selection.stepsPawn1(), selection.stepsPawn2()]).toEqual([2, 5]);
  });

  it('ignores a capturing split that arrives after the player set the steps', () => {
    splitSevenWithOpponent([SEVEN], 5); // 3 ahead of the first pawn
    const lateAnswer = new Subject<TestMoveResponse>();
    moves.answer = lateAnswer;
    selection.selectPawn('2:0');
    expect(moves.sent.at(-1)?.targetPawnId).toEqual({ playerId: '2', pawnNr: 0 });

    moves.answer = of({ tiles: [] });
    selection.setStepsPawn1('2');
    lateAnswer.next({ tiles: [], recommendedStepsPawn1: 3, recommendedStepsPawn2: 4 });

    expect([selection.stepsPawn1(), selection.stepsPawn2()]).toEqual([2, 5]);
  });
});
