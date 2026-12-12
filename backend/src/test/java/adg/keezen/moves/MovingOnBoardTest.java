package adg.keezen.moves;

import static org.junit.Assert.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import adg.keezen.CardsDeckInterface;
import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.keezen.TestCards;
import adg.keezen.TestGames;
import adg.keezen.TestMoves;
import adg.keezen.TestPawns;
import adg.keezen.TestTurns;
import adg.processing.ProcessOnBoard;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveRequest;
import com.adg.openapi.model.MoveResponse;
import com.adg.openapi.model.MoveResult;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.PositionKey;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MovingOnBoardTest {

  private MoveResponse moveResponse = new MoveResponse();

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

  // onboarding
  @Test
  void putPlayerOnBoard_WhenPossible() {
    // GIVEN
    Card ace = TestCards.replaceFirstWithAce(cardsDeck, 0);
    Pawn pawn1 = TestPawns.firstPawnOn(gameState, "0", new PositionKey("0", -2));

    // WHEN
    MoveRequest moveMessage = TestMoves.onBoard(pawn1, ace);
    ProcessOnBoard.process(gameState, moveMessage, moveResponse);

    // THEN
    // response message is correct
    assertEquals(
        new PositionKey("0", 0),
        moveResponse.getMovePawn1().getLast()); // moves the pawn to the correct tileNr
    assertEquals(pawn1.getPawnId(), moveResponse.getPawn1().getPawnId()); // moves the correct pawn
    // GameState is correct
    assertEquals(new PositionKey("0", 0), gameState.getPawn(pawn1).getCurrentTileId());
  }

  @Test
  void putPlayerOnBoard_ThenNextPlayerPlays() {
    // GIVEN
    Card ace = TestCards.replaceFirstWithAce(cardsDeck, 0);
    Pawn pawn1 = TestPawns.firstPawnOn(gameState, "0", new PositionKey("0", -2));

    // WHEN
    MoveRequest moveMessage = TestMoves.onBoard(pawn1, ace);
    ProcessOnBoard.process(gameState, moveMessage, moveResponse);

    // THEN
    assertEquals("1", gameState.getPlayerIdTurn());
  }

  @Test
  void putPlayerOnBoardAsLastCard_ThenNextPlayerPlays() {
    // GIVEN
    gameState.setPlayerIdTurn("0");
    for (int i = 0; i < 4; i++) {
      TestTurns.playATurn(gameState, cardsDeck, "0");
      TestTurns.playATurn(gameState, cardsDeck, "1");
      TestTurns.playATurn(gameState, cardsDeck, "2");
    }

    Card ace = TestCards.replaceFirstWithAce(cardsDeck, 0);
    Pawn pawn1 = TestPawns.firstPawnOn(gameState, "0", new PositionKey("0", -2));

    // WHEN
    MoveRequest moveMessage = TestMoves.onBoard(pawn1, ace);
    ProcessOnBoard.process(gameState, moveMessage, moveResponse);

    // THEN
    assertEquals("1", gameState.getPlayerIdTurn());
  }

  @Test
  void putPlayerNotOnBoard_WhenSamePlayerIsAlreadyThere() {
    // GIVEN
    Card ace = TestCards.replaceFirstWithAce(cardsDeck, 0);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("0", 0), new PositionKey("0", -1));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("0", 1), new PositionKey("0", 0));

    // WHEN
    MoveRequest moveMessage = TestMoves.onBoard(pawn1, ace);
    ProcessOnBoard.process(gameState, moveMessage, moveResponse);

    // THEN response msg is correct
    assertEquals(MoveResult.CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertTrue(moveResponse.getMovePawn1().isEmpty());
    assertNull(moveResponse.getPawn1());
    // THEN GameState is correct
    assertEquals(new PositionKey("0", -1), gameState.getPawn(pawn1).getCurrentTileId());
  }

  @Test
  void putPlayerNotOnBoard_WhenNotOnNestTiles() {
    // GIVEN
    Card ace = TestCards.replaceFirstWithAce(cardsDeck, 0);
    Pawn pawn1 = TestPawns.firstPawnOn(gameState, "0", new PositionKey("0", 3));

    // WHEN
    MoveRequest moveMessage = TestMoves.onBoard(pawn1, ace);
    ProcessOnBoard.process(gameState, moveMessage, moveResponse);

    // THEN response msg is correct
    assertEquals(MoveResult.CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertNull(moveResponse.getPawn1());
    assertTrue(moveResponse.getMovePawn1().isEmpty());
    // THEN GameState is correct
    assertEquals(3, gameState.getPawn(pawn1).getCurrentTileId().getTileNr());
  }

  @Test
  void putPlayerNotOnBoard_WhenOnFinishTiles() {
    // GIVEN
    Card king = TestCards.replaceFirstWithKing(cardsDeck, 0);
    Pawn pawn1 = TestPawns.firstPawnOn(gameState, "0", new PositionKey("0", 17));

    // WHEN
    MoveRequest moveMessage = TestMoves.onBoard(pawn1, king);
    ProcessOnBoard.process(gameState, moveMessage, moveResponse);

    // THEN response msg is correct
    assertEquals(MoveResult.CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertNull(moveResponse.getPawn1());
    assertTrue(moveResponse.getMovePawn1().isEmpty());
    // THEN GameState is correct
    assertEquals(17, gameState.getPawn(pawn1).getCurrentTileId().getTileNr());
  }
}
