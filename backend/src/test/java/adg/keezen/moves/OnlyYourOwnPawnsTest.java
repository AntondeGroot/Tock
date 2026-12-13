package adg.keezen.moves;

import static com.adg.openapi.model.MoveResult.CANNOT_MAKE_MOVE;
import static org.junit.jupiter.api.Assertions.assertEquals;

import adg.keezen.CardsDeckInterface;
import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.keezen.TestCards;
import adg.keezen.TestGames;
import adg.keezen.TestMoves;
import adg.keezen.TestPawns;
import adg.processing.ProcessOnMove;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveRejectionReason;
import com.adg.openapi.model.MoveResponse;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.PositionKey;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** A player moves only their own pawns. Teammates' pawns are covered by TeamMatePawnMoveTest. */
class OnlyYourOwnPawnsTest {

  private final MoveResponse moveResponse = new MoveResponse();

  private GameState gameState;
  private CardsDeckInterface cardsDeck;

  @BeforeEach
  void setUp() {
    GameSession engine = new GameSession();
    gameState = engine.getGameState();
    cardsDeck = engine.getCardsDeck();

    TestGames.withPlayers(gameState, 3);
  }

  @AfterEach
  void tearDown() {
    gameState.tearDown();
    cardsDeck.reset();
  }

  @Test
  void movingAnotherPlayersPawn_isRefused() {
    // GIVEN
    Pawn othersPawn = TestPawns.firstPawnOn(gameState, "1", new PositionKey("1", 6));
    Card five = TestCards.add(cardsDeck, 0, 5);

    // WHEN
    ProcessOnMove.process(gameState, TestMoves.move(othersPawn, five).playerId("0"), moveResponse);

    // THEN
    assertEquals(CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertEquals(MoveRejectionReason.NOT_YOUR_PAWN, moveResponse.getRejectionReason());
    assertEquals(new PositionKey("1", 6), gameState.getPawn(othersPawn).getCurrentTileId());
  }
}
