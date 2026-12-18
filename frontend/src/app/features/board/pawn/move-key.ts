import { MoveResponse } from '../../../api';

/**
 * Tells one move from the next: two pushes with the same key describe the same move. Empty when
 * there is no move. The pawns count as well as the paths: a Jack switching the same two pawns
 * straight back, picked in the other order, walks the very same two paths as the switch before it.
 */
export function moveKeyOf(move: MoveResponse | undefined): string {
  if (!move) return '';
  return JSON.stringify([
    move.pawn1?.pawnId,
    move.pawn2?.pawnId,
    move.movePawn1,
    move.movePawn2,
    move.movePawnKilledByPawn1,
    move.movePawnKilledByPawn2,
  ]);
}
