package adg.processing;

import com.adg.openapi.model.MoveRequest;
import com.adg.openapi.model.TempMessageType;

/** Questions about a {@link MoveRequest} itself, before it touches the game. */
final class MoveRequests {

  private MoveRequests() {}

  /** Whether the request is to make the move, rather than only to check it for a preview. */
  static boolean isMakeMove(MoveRequest request) {
    return TempMessageType.MAKE_MOVE.equals(request.getTempMessageType());
  }
}
