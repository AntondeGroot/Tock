package adg.services;

import static adg.keezen.UnitTests.GameStateUtil.createGame_With_NPlayers;
import static adg.keezen.UnitTests.GameStateUtil.givePlayerCard;
import static adg.keezen.UnitTests.GameStateUtil.place4PawnsOnFinish;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import adg.keezen.CardsDeckInterface;
import adg.keezen.GameSession;
import adg.keezen.GameState;
import com.adg.openapi.model.Card;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * {@link GameFinishedCallback}: tells the game room when a game is over, at the address the room
 * gave when it started the game. The room then goes back to its lobby at once — not only once every
 * player's browser has left the game, which one of them may never do.
 */
class GameFinishedCallbackTest {

  private static final String ROOM = "http://localhost:4100/rooms/room-1/game-finished";

  private final GameSession session = new GameSession("session-1");
  private final GameState gameState = session.getGameState();
  private final CardsDeckInterface cardsDeck = session.getCardsDeck();
  private final List<String> called = new ArrayList<>();

  @AfterEach
  void tearDown() {
    gameState.tearDown();
    cardsDeck.reset();
  }

  // Every change to a game is followed by a check. While someone is still playing, the room hears
  // nothing. When the last player brings their last pawn home, the room is called — once: the
  // checks after that game-over move (a push to each player, a bot looking for a turn) must not
  // send it again.
  @Test
  void theRoomIsCalledOnce_whenTheLastPlayerFinishes() {
    GameFinishedCallback callback = new GameFinishedCallback(called::add);
    createGame_With_NPlayers(gameState, 2);
    callback.register("session-1", ROOM);

    callback.afterChange("session-1", session);
    assertEquals(List.of(), called, "nobody has finished yet");

    place4PawnsOnFinish(gameState, "0");
    place4PawnsOnFinish(gameState, "1");
    Card card = givePlayerCard(cardsDeck, 0, 5);
    gameState.finishTurn("0", card, true);

    callback.afterChange("session-1", session);
    callback.afterChange("session-1", session);
    assertEquals(List.of(ROOM), called);
  }

  // The room is called from within the game's last move. A game started without a room to call
  // (a test, a game started by hand) ends as before. A room that cannot be reached — restarting,
  // say — must not turn that last move into an error for the player who made it: the call is
  // logged and given up. The room still lets go of the game once its players have left, or after
  // an hour without a change.
  @Test
  void aGameWithoutARoomToCall_orWhoseRoomCannotBeReached_stillEndsNormally() {
    createGame_With_NPlayers(gameState, 2);
    place4PawnsOnFinish(gameState, "0");
    place4PawnsOnFinish(gameState, "1");
    gameState.finishTurn("0", givePlayerCard(cardsDeck, 0, 5), true);

    GameFinishedCallback noRoom = new GameFinishedCallback(called::add);
    noRoom.register("session-1", null);
    noRoom.afterChange("session-1", session);
    assertEquals(List.of(), called);

    GameFinishedCallback roomDown = new GameFinishedCallback(url -> {
      called.add(url);
      throw new IllegalStateException("Connection refused");
    });
    roomDown.register("session-1", ROOM);
    assertDoesNotThrow(() -> roomDown.afterChange("session-1", session));
    assertDoesNotThrow(() -> roomDown.afterChange("session-1", session));
    assertEquals(List.of(ROOM), called, "tried once, then given up");
  }
}
