import { Pawn as ApiPawn, Player } from '../../api';
import { seatColor } from '../../player-colors';
import { BoardGeometry, Pt, Tile } from './geometry/board-geometry';
import { countBadgeSpot } from './geometry/count-badge';
import { pawnKey } from './pawn/pawn-key';

// Pure projections from (board geometry + server state) to the view models the board renders.
// Kept out of the component so they can be unit-tested with plain inputs — no signals, no DI.

const NEUTRAL_TILE = '#f2f2f2'; // the shared track; home/finish tiles take the seat colour
/**
 * Pawns stack by their height on the board, a lower one in front, and all of them above what the
 * large board lays on it: an opponent's face-down card stack (z-index 50, the card library's) and
 * the count over it (51, board.scss). A pawn by a count hides the count, as it is what you play.
 */
export const PAWN_LAYER = 60;

/** A board tile plus the colour it renders in. */
export interface TileVM extends Tile {
  color: string;
}

/** A pawn placed for rendering: pixel position, stacking, seat colour and team. */
export interface PawnVM {
  id: string;
  x: number;
  y: number;
  zIndex: number;
  color: string;
  teamId: number | null;
}

/** Colour each player's home/finish tiles by seat; the shared track stays neutral. */
export function projectTiles(g: BoardGeometry, players: Player[]): TileVM[] {
  const seatOf = (playerId: string) => players.find((p) => p.id === playerId);
  const emptySeat = (playerId: string) => seatOf(playerId)?.placeholder === true;
  // The tiles a seat owns: its nest (negative), its start tile (0) and its finish lane (16+).
  // Everything between is the shared track that all pawns travel.
  const ownTile = (tileNr: number) => tileNr <= 0 || tileNr >= 16;
  return (
    g.tiles
      // An empty seat is board to cross, not somewhere to live: no nest and no finish lane, only
      // the track — its start tile included, which no one owns and every pawn passes over.
      .filter((t) => !emptySeat(t.playerId) || (t.tileNr >= 0 && t.tileNr < 16))
      .map((t) => ({
        ...t,
        color:
          ownTile(t.tileNr) && !emptySeat(t.playerId)
            ? seatColor(seatOf(t.playerId)?.playerInt)
            : NEUTRAL_TILE,
      }))
  );
}

/**
 * Place each pawn: while it's moving, its position comes from the `anim`
 * override instead of the server's already-final tile. Pawns whose tile has no geometry drop out.
 */
export function projectPawns(
  g: BoardGeometry,
  pawns: ApiPawn[],
  players: Player[],
  anim: ReadonlyMap<string, Pt>,
): PawnVM[] {
  const playerOf = (playerId: string) => players.find((p) => p.id === playerId);
  const colorOf = (playerId: string) => seatColor(playerOf(playerId)?.playerInt);
  const teamOf = (playerId: string) => playerOf(playerId)?.teamId ?? null;
  return pawns
    .map((pawn): PawnVM | null => {
      const id = pawnKey(pawn.pawnId);
      const a = anim.get(id);
      let x: number, y: number;
      if (a) {
        x = a.x;
        y = a.y;
      } else {
        const tile = pawn.currentTileId;
        const pt = g.position(tile.playerId, tile.tileNr);
        if (!pt) return null;
        x = pt.x;
        y = pt.y;
      }
      return {
        id,
        x,
        y,
        zIndex: PAWN_LAYER + Math.round(y),
        color: colorOf(pawn.playerId),
        teamId: teamOf(pawn.playerId),
      };
    })
    .filter((p): p is PawnVM => p !== null);
}

/** An opponent's card count, drawn as a small badge beside their nest on the large board. */
export interface CountBadgeVM extends Pt {
  playerId: string;
  count: number;
  color: string;
}

/** A badge for every other seated player, with the number of cards they hold. */
export function projectCountBadges(
  g: BoardGeometry,
  counts: Record<string, number>,
  players: Player[],
  viewerId: string | null,
): CountBadgeVM[] {
  return players
    .filter((p) => p.id !== viewerId && counts[p.id] !== undefined)
    .flatMap((p) => {
      const spot = countBadgeSpot(g, p.id);
      return spot
        ? [{ playerId: p.id, ...spot, count: counts[p.id], color: seatColor(p.playerInt) }]
        : [];
    });
}

/** A player's nest on a large layout: a round disc in their colour, the holes drawn over it. */
export interface NestDiscVM extends Pt {
  playerId: string;
  color: string;
}

/** A disc under each seated player's nest, centred on its four holes. */
export function projectNestDiscs(g: BoardGeometry, players: Player[]): NestDiscVM[] {
  return players
    .filter((p) => p.placeholder !== true)
    .flatMap((p) => {
      const holes = g.tiles.filter((t) => t.playerId === p.id && t.tileNr < 0);
      if (holes.length === 0) return [];
      const x = holes.reduce((sum, t) => sum + t.x, 0) / holes.length;
      const y = holes.reduce((sum, t) => sum + t.y, 0) / holes.length;
      return [{ playerId: p.id, x, y, color: seatColor(p.playerInt) }];
    });
}
