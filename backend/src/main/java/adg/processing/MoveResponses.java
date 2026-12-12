package adg.processing;

import adg.keezen.GameState;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveRejectionReason;
import com.adg.openapi.model.MoveResponse;
import com.adg.openapi.model.MoveResult;
import com.adg.openapi.model.PositionKey;

/** Helpers for filling in a {@link MoveResponse}: clearing it, or marking it as rejected. */
final class MoveResponses {

  private MoveResponses() {}

  /** Forget the pawns and route an earlier attempt filled in. */
  static void clear(MoveResponse response) {
    response.setPawn1(null);
    response.setPawn2(null);
    response.setMoveType(null);
    response.setMovePawn1(null);
    response.setMovePawn2(null);
  }

  static void reject(MoveResponse response, MoveResult result, MoveRejectionReason reason) {
    response.setResult(result);
    response.setRejectionReason(reason);
  }

  static void reject(
      MoveResponse response, MoveResult result, MoveRejectionReason reason, Integer detail) {
    response.setRejectionDetail(detail);
    reject(response, result, reason);
  }

  /**
   * Refuse a move whose pawn would land on {@code tile}, where another of its own player's pawns
   * stands — and name that tile, so the preview can mark it as not allowed.
   */
  static void rejectOwnPawnOn(MoveResponse response, PositionKey tile) {
    reject(
        response, MoveResult.CANNOT_MAKE_MOVE, MoveRejectionReason.DESTINATION_OCCUPIED_BY_OWN_PAWN);
    response.setBlockedTile(tile);
  }

  /**
   * Guard shared by the move processors: the player must still hold the card they're trying to
   * play. Rejects (and returns {@code false}) when they don't — e.g. the card was already played
   * and is now on the pile, so it can't be re-used even for a CHECK preview.
   */
  static boolean requireCardHeld(GameState gs, String playerId, Card card, MoveResponse response) {
    if (!gs.playerHasCard(playerId, card)) {
      reject(response, MoveResult.PLAYER_DOES_NOT_HAVE_CARD, MoveRejectionReason.DONT_HAVE_CARD);
      return false;
    }
    return true;
  }
}
