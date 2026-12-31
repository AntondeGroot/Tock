package adg.processing.legal;

import static adg.util.CardValueCheck.isSeven;
import static com.adg.openapi.model.MoveResult.CAN_MAKE_MOVE;

import adg.keezen.GameState;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveRequest;
import com.adg.openapi.model.MoveResponse;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.PawnId;

/**
 * Finds how to split a 7 between the two selected pawns so that one of them sends a given
 * opponent's pawn home. Every split is checked as the real move is, so blockades, turning around
 * and the first pawn having moved before the second all count. The pawns are never swapped.
 */
public final class CapturingSplit {

  private static final int SEVEN_STEPS = 7;

  private CapturingSplit() {}

  /**
   * @return {@code [stepsPawn1, stepsPawn2]}, or {@code null} when no split captures the request's
   *     target. When either pawn could do it, the first one does. A teammate's pawn is no target:
   *     sending it home is allowed, but never what a player is helped to do.
   */
  public static int[] find(GameState gs, MoveRequest request) {
    if (request.getPawn1Id() == null || request.getPawn2Id() == null || !playsASeven(gs, request)) {
      return null;
    }
    Pawn target = gs.getPawn(request.getTargetPawnId());
    if (target == null || gs.sameTeam(request.getPlayerId(), target.getPlayerId())) {
      return null;
    }

    int[] bySecondPawn = null;
    for (int steps1 = 0; steps1 <= SEVEN_STEPS; steps1++) {
      int[] split = {steps1, SEVEN_STEPS - steps1};
      MoveResponse response = MoveChecks.checkSplit(gs, request, split[0], split[1]);
      if (!CAN_MAKE_MOVE.equals(response.getResult())) continue;
      if (captures(response.getPawnKilledByPawn1(), target.getPawnId())) return split;
      if (bySecondPawn == null && captures(response.getPawnKilledByPawn2(), target.getPawnId())) {
        bySecondPawn = split;
      }
    }
    return bySecondPawn;
  }

  private static boolean playsASeven(GameState gs, MoveRequest request) {
    Integer cardId = request.getCardId();
    if (cardId == null) return false;
    Card card = gs.getCard(cardId, request.getPlayerId());
    return card != null && isSeven(card);
  }

  private static boolean captures(Pawn killed, PawnId target) {
    return killed != null && killed.getPawnId().equals(target);
  }
}
