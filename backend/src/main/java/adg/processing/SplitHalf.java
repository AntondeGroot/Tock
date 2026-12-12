package adg.processing;

import static com.adg.openapi.model.MoveResult.CAN_MAKE_MOVE;

import com.adg.openapi.model.MoveRequest;
import com.adg.openapi.model.MoveResponse;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.PositionKey;
import java.util.List;

/**
 * One pawn's part of a 7-split: a single move of that pawn, first checked, then made. Its
 * {@code response} is a single move's, which calls the moving pawn "pawn 1" — whichever of the
 * split's two pawns this half moves. The methods here read it that way, so the split need not.
 */
record SplitHalf(MoveRequest request, MoveResponse response) {

  static SplitHalf of(MoveRequest request) {
    return new SplitHalf(request, new MoveResponse());
  }

  boolean canBeMade() {
    return CAN_MAKE_MOVE.equals(response.getResult());
  }

  /** The tiles this half's pawn walks. */
  List<PositionKey> path() {
    return response.getMovePawn1();
  }

  PositionKey landsOn() {
    return path().getLast();
  }

  /** The opponent's pawn this half sends home, or null. */
  Pawn killed() {
    return response.getPawnKilledByPawn1();
  }

  /** The way home of the pawn this half sends home: empty when it sends none. */
  List<PositionKey> killPath() {
    return response.getMovePawnKilledByPawn1();
  }
}
