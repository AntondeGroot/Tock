import { Pawn, Player } from '../../../api';

/**
 * Whether a pawn stands on its own player's start tile. A Jack can't switch it away from there;
 * the backend enforces the same rule (ProcessOnSwitch.pawn2IsNotOnOwnStart).
 */
export function isOnOwnStart({ playerId, currentTileId }: Pawn): boolean {
  return currentTileId.tileNr === 0 && currentTileId.playerId === playerId;
}

/** The players in the order of play, as the roster shows them. */
export function inSeatOrder(players: Player[]): Player[] {
  return [...players].sort((a, b) => (a.playerInt ?? 0) - (b.playerInt ?? 0));
}
