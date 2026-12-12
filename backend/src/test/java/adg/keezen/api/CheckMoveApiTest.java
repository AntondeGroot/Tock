package adg.keezen.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import adg.keezen.api.support.ApiUtil;
import adg.keezen.api.support.ApiCallsHelper;
import adg.keezen.api.support.BaseUnitTest;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The move check the board previews with: what it answers for a move the server would refuse. */
class CheckMoveApiTest extends BaseUnitTest {

  private static final int FIVE = 5;

  private final ApiCallsHelper api = new ApiCallsHelper();

  // A refused move has no landing tile to show, so the check names the tile that stops it instead:
  // that is all the board needs to mark the problem in red.
  @Test
  void aMoveOntoYourOwnPawn_NamesThatTileAsBlocked() {
    // GIVEN player 0 holding a five, with one pawn on tile 5 and another on tile 10
    String sessionId = ApiUtil.createStandardGame();
    String player0 = ApiUtil.getPlayerid(sessionId, 0);
    api.setHandForPlayer(sessionId, player0, FIVE);
    ApiUtil.setPawnPosition(sessionId, player0, 0, player0, 5);
    ApiUtil.setPawnPosition(sessionId, player0, 1, player0, 10);

    // WHEN the board checks walking the first pawn five steps
    Map<String, Object> response =
        api.checkMove(
            sessionId,
            player0,
            Map.of(
                "playerId", player0,
                "cardId", FIVE, // a card's uuid is its value in setHandForPlayer
                "pawn1Id", Map.of("playerId", player0, "pawnNr", 0),
                "stepsPawn1", FIVE,
                "moveType", "move"));

    // THEN it names tile 10 as blocked
    assertEquals(
        List.of(Map.of("playerId", player0, "tileNr", 10)), response.get("blockedTiles"));
  }
}
