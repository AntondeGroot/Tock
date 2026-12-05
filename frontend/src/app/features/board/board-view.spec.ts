import { describe, expect, it } from 'vitest';
import { Pawn as ApiPawn, Player } from '../../api';
import { seatColor } from '../../player-colors';
import { Pt, buildBoard } from './geometry/board-geometry';
import { projectCountBadges, projectNestDiscs, projectPawns, projectTiles } from './board-view';
import { countBadgeSpot } from './geometry/count-badge';
import { buildLargeBoard } from './geometry/large/large-board';
import { pawnKey } from './pawn/pawn-key';

// A real geometry for a 3-player game (viewer = player 0), so the projections are exercised
// against the same board maths the app uses.
const PLAYERS: Player[] = [
  { id: '0', name: 'P0', playerInt: 0, teamId: 1 },
  { id: '1', name: 'P1', playerInt: 1, teamId: 2 },
  { id: '2', name: 'P2', playerInt: 2, teamId: 1 },
];
const geo = () => buildBoard([...PLAYERS.map((p) => ({ id: p.id, playerInt: p.playerInt! }))], '0');

const nestPawn = (playerId: string, pawnNr: number): ApiPawn => ({
  playerId,
  pawnId: { playerId, pawnNr },
  currentTileId: { playerId, tileNr: -(pawnNr + 1) }, // nest tiles -1..-4 always exist
  nestTileId: { playerId, tileNr: -(pawnNr + 1) },
});

describe('projectTiles', () => {
  it('colours home/finish tiles by seat and leaves the shared track neutral', () => {
    const tiles = projectTiles(geo(), PLAYERS);
    const track = tiles.find((t) => t.playerId === '0' && t.tileNr === 5)!;
    const nest = tiles.find((t) => t.playerId === '0' && t.tileNr === -1)!;
    const finish = tiles.find((t) => t.playerId === '0' && t.tileNr >= 16)!;

    expect(track.color).toBe('#f2f2f2');
    expect(nest.color).toBe(seatColor(0));
    expect(finish.color).toBe(seatColor(0));
  });

  // An empty seat of a widened two-player board is board to cross, not somewhere to live: it has
  // nobody to colour it, no pawns to nest and no finish to aim for. Only its track is drawn — its
  // start tile included, which here belongs to no one and every pawn simply passes over.
  it('draws an empty seat as plain track, with no nest, finish or seat colour', () => {
    const widened: Player[] = [
      { id: '0', name: 'P0', playerInt: 0 },
      { id: 'empty-seat-p1', name: '', playerInt: 1, placeholder: true },
      { id: '2', name: 'P2', playerInt: 2 },
      { id: 'empty-seat-p3', name: '', playerInt: 3, placeholder: true },
    ];
    const board = buildBoard(
      widened.map((p) => ({ id: p.id, playerInt: p.playerInt! })),
      '0',
    );
    const tiles = projectTiles(board, widened);
    const empty = tiles.filter((t) => t.playerId === 'empty-seat-p1');

    // the full 0..15 stretch of track is there to be travelled (geometry order is not tile order)
    expect(empty.map((t) => t.tileNr).sort((a, b) => a - b)).toEqual([...Array(16).keys()]);
    // …and every one of it is plain, the start tile included
    expect(empty.every((t) => t.color === '#f2f2f2')).toBe(true);
    // …while a seated player next to it keeps their own coloured nest and finish
    expect(tiles.find((t) => t.playerId === '2' && t.tileNr === -1)!.color).toBe(seatColor(2));
  });
});

describe('projectPawns', () => {
  it('places a pawn on its server tile with its seat colour, team and zIndex', () => {
    const pawn = nestPawn('1', 0);
    const [vm] = projectPawns(geo(), [pawn], PLAYERS, new Map());
    expect(vm.id).toBe(pawnKey(pawn.pawnId));
    expect(vm.color).toBe(seatColor(1));
    expect(vm.teamId).toBe(2);
    expect(vm.zIndex).toBe(Math.round(vm.y));
  });

  it('uses the animation override position while a pawn is moving', () => {
    const pawn = nestPawn('0', 0);
    const anim = new Map([[pawnKey(pawn.pawnId), { x: 12, y: 34 }]]);
    const [vm] = projectPawns(geo(), [pawn], PLAYERS, anim);
    expect(vm.x).toBe(12);
    expect(vm.y).toBe(34);
  });

  // On a large layout a pawn at home stands in one of its nest's small holes, so it is drawn
  // smaller. That holds while it stands still there: a pawn walking out of the nest — or anywhere
  // else, here on the track — is drawn at its usual size.
  it.each([
    ['standing in its nest', nestPawn('0', 0), new Map<string, Pt>(), true],
    [
      'on the track',
      { ...nestPawn('0', 1), currentTileId: { playerId: '1', tileNr: 3 } },
      new Map<string, Pt>(),
      false,
    ],
    [
      'walking out of its nest',
      nestPawn('0', 2),
      new Map([[pawnKey({ playerId: '0', pawnNr: 2 }), { x: 1, y: 2 }]]),
      false,
    ],
  ])('tells whether a pawn %s is at home', (_where, pawn, anim, home) => {
    const [vm] = projectPawns(geo(), [pawn], PLAYERS, anim);

    expect(vm.home).toBe(home);
  });

  it('drops a pawn whose tile has no geometry', () => {
    const ghost: ApiPawn = {
      playerId: '0',
      pawnId: { playerId: '0', pawnNr: 0 },
      currentTileId: { playerId: 'nobody', tileNr: 999 },
      nestTileId: { playerId: '0', tileNr: -1 },
    };
    expect(projectPawns(geo(), [ghost], PLAYERS, new Map())).toHaveLength(0);
  });
});

describe('projectCountBadges', () => {
  // On the large board each other player's hand shows as a badge: the number of cards they hold,
  // in their seat colour, on the spot beside their nest. The viewer sees their own hand, so they
  // get no badge.
  it('gives each opponent a badge with their card count and colour, and the viewer none', () => {
    const badges = projectCountBadges(geo(), { '0': 5, '1': 4, '2': 3 }, PLAYERS, '0');

    expect(badges).toEqual([
      { playerId: '1', ...countBadgeSpot(geo(), '1'), count: 4, color: seatColor(1) },
      { playerId: '2', ...countBadgeSpot(geo(), '2'), count: 3, color: seatColor(2) },
    ]);
  });
});

describe('projectNestDiscs', () => {
  // On a large layout each nest is a round disc in the player's colour, with the four nest tiles
  // drawn on it as holes: so the disc sits in the middle of those four. An empty seat (a widened
  // table's placeholder) keeps no pawns, so it gets no nest to draw.
  it("puts a disc in seat colour under each seated player's nest, none for an empty seat", () => {
    const table: Player[] = [...PLAYERS, { id: '3', name: '', playerInt: 3, placeholder: true }];
    const g = buildLargeBoard(
      table.map((p) => ({ id: p.id, playerInt: p.playerInt! })),
      '0',
    )!;

    const discs = projectNestDiscs(g, table);

    const middleOfNest = (playerId: string) => {
      const holes = [-1, -2, -3, -4].map((nr) => g.position(playerId, nr)!);
      return {
        x: holes.reduce((sum, h) => sum + h.x, 0) / 4,
        y: holes.reduce((sum, h) => sum + h.y, 0) / 4,
      };
    };
    expect(discs).toEqual(
      ['0', '1', '2'].map((id) => ({
        playerId: id,
        ...middleOfNest(id),
        color: seatColor(Number(id)),
      })),
    );
  });
});
