import { describe, expect, it } from 'vitest';
import { MoveResponse, Pawn, PositionKey } from '../../../api';
import { BoardGeometry, Pt, buildBoard } from '../geometry/board-geometry';
import { buildLargeBoard } from '../geometry/large/large-board';
import { moveAnimation } from './move-animation';

/** A board laid out as one straight line: 10px per tile, so at 0.1px/ms a tile takes 100ms. */
const lineBoard = {
  position: (_playerId: string, tileNr: number) => ({ x: tileNr * 10, y: 0 }),
} as unknown as BoardGeometry;

const pawn = (pawnNr: number): Pawn => ({
  playerId: '1',
  pawnId: { playerId: '1', pawnNr },
  currentTileId: { playerId: '1', tileNr: 0 },
  nestTileId: { playerId: '1', tileNr: -pawnNr - 1 },
});

const path = (...tileNrs: number[]): PositionKey[] =>
  tileNrs.map((tileNr) => ({ playerId: '1', tileNr }));

describe('moveAnimation', () => {
  // Tile 16 is the first finish tile, so this walks from the last stretch of the board into the
  // lane. Its landing time is what the pawn-home sound is scheduled by.
  it('reports when a pawn coming in off the board lands in its finish lane', () => {
    // GIVEN a pawn walking from board tile 14 to finish tile 17
    const move: MoveResponse = { pawn1: pawn(0), movePawn1: path(14, 15, 17) };

    // WHEN the move is turned into an animation
    const { finishLandingsMs } = moveAnimation(lineBoard, move);

    // THEN its landing is reported: 3 tiles at 100ms each
    expect(finishLandingsMs).toEqual([300]);
  });

  // Shuffling along the lane is not coming home: the pawn was home already, so it earns no sound.
  it('does not report a pawn moving from one finish tile to another', () => {
    // GIVEN a pawn walking from finish tile 16 to finish tile 18
    const move: MoveResponse = { pawn1: pawn(0), movePawn1: path(16, 18) };

    // WHEN the move is turned into an animation
    const { finishLandingsMs } = moveAnimation(lineBoard, move);

    // THEN no landing is reported
    expect(finishLandingsMs).toEqual([]);
  });

  // Too many steps send a pawn up the lane, off its end and back out: its path holds a finish tile,
  // but the pawn ends up on the board. Only where it lands counts, not what it touched on the way.
  it('does not report a pawn that bounces off the finish lane back onto the board', () => {
    // GIVEN a pawn walking from board tile 13 up to finish tile 19 and back to board tile 14
    const move: MoveResponse = { pawn1: pawn(0), movePawn1: path(13, 19, 15, 14) };

    // WHEN the move is turned into an animation
    const { finishLandingsMs } = moveAnimation(lineBoard, move);

    // THEN no landing is reported
    expect(finishLandingsMs).toEqual([]);
  });

  // The two legs of a 7-split walk different distances, so the time reported must be that of the
  // pawn that came home. It is pawn 2 here, so reading pawn 1's walk by mistake would show up.
  it('reports only the pawn that came home when a split moves another along the board', () => {
    // GIVEN a split: pawn 1 stays on the board, pawn 2 walks from tile 14 into the finish lane
    const move: MoveResponse = {
      pawn1: pawn(0),
      movePawn1: path(2, 7),
      pawn2: pawn(1),
      movePawn2: path(14, 16),
    };

    // WHEN the move is turned into an animation
    const { finishLandingsMs } = moveAnimation(lineBoard, move);

    // THEN only pawn 2's landing is reported: 2 tiles at 100ms each, not pawn 1's 500ms
    expect(finishLandingsMs).toEqual([200]);
  });

  describe('on a board with corners of its own', () => {
    // The server sends the cross's corners as waypoints (tiles 1, 7 and 13 of a section, and 15
    // where a section ends), and the pawn walks straight lines between them. Every large layout —
    // the H, the turned combs, the 7's side comb with its feet — turns at tiles of its own, so the
    // pawn must find every tile between two waypoints itself, or it cuts across the board. Given
    // only where a move starts and ends — the fewest waypoints there can be — it must walk exactly
    // the track between them: every move from every tile, forwards up to 13, backwards (a 4) up to 4.
    it.each([4, 5, 6, 7, 8])(
      'walks every move along the track of the large board for %i players, round every corner',
      (n) => {
        // GIVEN that many players' large board, and its track in the order pawns go round it
        const board = buildLargeBoard(tableOf(n), '0')!;
        const track = trackInPlayOrder(n);

        for (const [from, start] of track.entries()) {
          for (const steps of MOVES) {
            const end = track[(from + steps + track.length) % track.length];
            const passed = Array.from({ length: Math.abs(steps) + 1 }, (_, k) =>
              track.at((from + Math.sign(steps) * k) % track.length)!,
            );

            // WHEN a move straight from its start to its end is turned into an animation
            const points = walkOf(board, {
              pawn1: pawnOf(start.playerId),
              movePawn1: [start, end],
            });

            // THEN the pawn passes every track tile in between, in order
            expect(points, `${steps} from ${start.playerId}:${start.tileNr}`).toEqual(
              passed.map((t) => board.position(t.playerId, t.tileNr)),
            );
          }
        }
      },
    );

    // A Jack swaps two pawns: they trade places straight across the board, as on the cross, and
    // must not walk round the track to reach each other.
    it('swaps two pawns of a Jack straight across, not along the track', () => {
      // GIVEN the H, and player 0's pawn on its tile 3 switching with player 2's on its tile 8
      const h = buildLargeBoard(tableOf(4), '0')!;
      const move: MoveResponse = {
        pawn1: pawnOf('0'),
        pawn2: pawnOf('2'),
        movePawn1: [at('0', 3), at('2', 8)],
        movePawn2: [at('2', 8), at('0', 3)],
        moveType: 'switch',
      };

      // WHEN the move is turned into an animation
      const { walks } = moveAnimation(h, move);

      // THEN each pawn goes from where it stands straight to the other's tile
      expect(walks.map((w) => w.points)).toEqual([
        [h.position('0', 3), h.position('2', 8)],
        [h.position('2', 8), h.position('0', 3)],
      ]);
    });

    // The cross is the board the server's waypoints were made for: its pawns keep walking exactly
    // those, straight from corner to corner, as they always have.
    it('keeps the server’s waypoints as they are on the cross', () => {
      // GIVEN the cross for 4 players, and a pawn walking a whole section
      const cross = buildBoard(tableOf(4), '0');

      // WHEN the move is turned into an animation
      const points = walkOf(cross, { pawn1: pawnOf('0'), movePawn1: wholeSection('0') });

      // THEN it walks just the five waypoints
      expect(points).toEqual([0, 1, 7, 13, 15].map((nr) => cross.position('0', nr)));
    });
  });
});

/** The players round a table of `n`, ids '0', '1', … in play order. */
const tableOf = (n: number) =>
  Array.from({ length: n }, (_, i) => ({ id: String(i), playerInt: i }));

/** A pawn of player `id`. */
const pawnOf = (id: string): Pawn => ({
  ...pawn(0),
  playerId: id,
  pawnId: { playerId: id, pawnNr: 0 },
});

const at = (playerId: string, tileNr: number): PositionKey => ({ playerId, tileNr });

/** A walk over a whole section, 0 to 15, as the server sends it: only the cross's corners between. */
const wholeSection = (id: string): PositionKey[] => [0, 1, 7, 13, 15].map((nr) => at(id, nr));

/** Every move a single pawn can make along the track: up to 13 forwards, a 4 backwards. */
const MOVES = [...Array.from({ length: 13 }, (_, k) => k + 1), -1, -2, -3, -4];

/** Every track tile in the order pawns go round: each player's 0 to 15, player after player. */
const trackInPlayOrder = (n: number): PositionKey[] =>
  tableOf(n).flatMap(({ id }) => Array.from({ length: 16 }, (_, nr) => at(id, nr)));

/** The points the moved pawn walks. */
const walkOf = (board: BoardGeometry, move: MoveResponse): Pt[] =>
  moveAnimation(board, move).walks[0].points;
