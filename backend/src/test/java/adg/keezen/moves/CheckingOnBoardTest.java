package adg.keezen.moves;

import static com.adg.openapi.model.MoveResult.CANNOT_MAKE_MOVE;
import static com.adg.openapi.model.MoveResult.CAN_MAKE_MOVE;
import static org.junit.jupiter.api.Assertions.assertEquals;

import adg.keezen.CardsDeckInterface;
import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.keezen.TestCards;
import adg.keezen.TestGames;
import adg.keezen.TestMoves;
import adg.processing.ProcessOnBoard;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveRequest;
import com.adg.openapi.model.MoveResponse;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.PositionKey;
import com.adg.openapi.model.TempMessageType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class CheckingOnBoardTest {

  private MoveResponse moveResponse = new MoveResponse();

  private GameState gameState;
  private CardsDeckInterface cardsDeck;

  @BeforeEach
  void setUp() {
    GameSession engine = new GameSession();
    gameState = engine.getGameState();
    cardsDeck = engine.getCardsDeck();

    TestGames.withPlayers(gameState, 8);
  }

  @AfterEach
  void tearDown() {
    gameState.tearDown();
    cardsDeck.reset();
  }

  @Test
  void checkingAPawnComingOut_keepsTheCardInTheHand() {
    // GIVEN
    Card card = TestCards.replaceFirstWithAce(cardsDeck, 0);
    int nrCards = cardsDeck.getCardsForPlayer("0").size();
    Pawn pawn1 =
        new Pawn().playerId("0").pawnId(new PawnId("0", 1)).currentTileId(new PositionKey("0", -1));

    // WHEN
    MoveRequest moveMessage = TestMoves.onBoard(pawn1, card);
    moveMessage.setTempMessageType(TempMessageType.CHECK_MOVE);
    ProcessOnBoard.process(gameState, moveMessage, moveResponse);

    // THEN the check says yes, and plays nothing
    assertEquals(CAN_MAKE_MOVE, moveResponse.getResult());
    assertEquals(nrCards, cardsDeck.getCardsForPlayer("0").size());
  }

  @Test
  void checkingAPawnComingOut_withAThree_isRefused() {
    // GIVEN
    Card card = TestCards.add(cardsDeck, 0, 3);
    Pawn pawn1 =
        new Pawn().playerId("0").pawnId(new PawnId("0", 1)).currentTileId(new PositionKey("0", -1));

    // WHEN
    MoveRequest moveMessage = TestMoves.onBoard(pawn1, card);
    moveMessage.setTempMessageType(TempMessageType.CHECK_MOVE);
    ProcessOnBoard.process(gameState, moveMessage, moveResponse);

    // THEN
    assertEquals(CANNOT_MAKE_MOVE, moveResponse.getResult());
  }
}
