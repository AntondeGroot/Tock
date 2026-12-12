package adg.keezen.finish;

import static com.adg.openapi.model.MoveResult.CANNOT_MAKE_MOVE;
import static com.adg.openapi.model.MoveResult.CAN_MAKE_MOVE;
import static org.junit.jupiter.api.Assertions.*;

import adg.keezen.CardsDeckInterface;
import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.keezen.TestCards;
import adg.keezen.TestGames;
import adg.keezen.TestMoves;
import adg.keezen.TestPawns;
import adg.processing.ProcessOnMove;
import adg.util.Log;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveRequest;
import com.adg.openapi.model.MoveResponse;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.PositionKey;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MovingOnFinishTilesTest {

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
  void moveFromLastSectionOntoFinish() {
    // GIVEN
    Card card = TestCards.add(cardsDeck, 1, 3);
    Pawn pawn1 = TestPawns.firstPawnOn(gameState, "1", new PositionKey("0", 14));

    // WHEN
    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    // THEN response message is correct
    assertEquals(CAN_MAKE_MOVE, moveResponse.getResult());
    assertEquals(
        new PositionKey("1", 17),
        moveResponse.getMovePawn1().getLast()); // moves the pawn to the correct tile
    assertEquals(pawn1.getPawnId(), moveResponse.getPawn1().getPawnId()); // moves the correct pawn
    // THEN Gamestate is correct
    assertEquals(new PositionKey("1", 17), gameState.getPawn(pawn1).getCurrentTileId());
  }

  @Test
  void moveFurtherDownFinishTile() {
    // GIVEN
    Card card = TestCards.add(cardsDeck, 1, 3);
    Pawn pawn1 = TestPawns.firstPawnOn(gameState, "1", new PositionKey("1", 16));

    // WHEN
    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    // THEN response message is correct
    assertEquals(CAN_MAKE_MOVE, moveResponse.getResult());
    assertEquals(
        new PositionKey("1", 19),
        moveResponse.getMovePawn1().getLast()); // moves the pawn to the correct tile
    assertEquals(pawn1.getPawnId(), moveResponse.getPawn1().getPawnId()); // moves the correct pawn
    // THEN Gamestate is correct
    assertEquals(new PositionKey("1", 19), gameState.getPawn(pawn1).getCurrentTileId());
  }

  @Test
  void moveBackwardsOnFinishTiles_NegativeSteps() {
    // GIVEN
    Card card = TestCards.add(cardsDeck, 1, -2);
    Pawn pawn1 = TestPawns.firstPawnOn(gameState, "1", new PositionKey("1", 19));

    // WHEN
    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    // THEN response message is correct
    assertEquals(
        new PositionKey("1", 17),
        moveResponse.getMovePawn1().getLast()); // moves the pawn to the correct tile
    assertEquals(pawn1.getPawnId(), moveResponse.getPawn1().getPawnId()); // moves the correct pawn
    // THEN Gamestate is correct
    assertEquals(new PositionKey("1", 17), gameState.getPawn(pawn1).getCurrentTileId());
  }

  @Test
  void moveBackwardsOnFinishTiles_NegativeSteps_NotEndposition() {
    // GIVEN
    Card card = TestCards.add(cardsDeck, 1, -1);
    Pawn pawn1 = TestPawns.firstPawnOn(gameState, "1", new PositionKey("1", 18));

    // WHEN
    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    // THEN response message is correct
    assertEquals(
        new PositionKey("1", 17),
        moveResponse.getMovePawn1().getLast()); // moves the pawn to the correct tile
    assertEquals(pawn1.getPawnId(), moveResponse.getPawn1().getPawnId()); // moves the correct pawn
    // THEN Gamestate is correct
    assertEquals(new PositionKey("1", 17), gameState.getPawn(pawn1).getCurrentTileId());
  }

  @Test
  void moveBackwardsOnFinishTiles_PositiveSteps() {
    // GIVEN
    Card card = TestCards.add(cardsDeck, 1, 3);
    Pawn pawn1 = TestPawns.firstPawnOn(gameState, "1", new PositionKey("1", 18));

    // WHEN
    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    // THEN response message is correct
    assertEquals(CAN_MAKE_MOVE, moveResponse.getResult());
    assertEquals(
        new PositionKey("1", 17),
        moveResponse.getMovePawn1().getLast()); // moves the pawn to the correct tile
    assertEquals(pawn1.getPawnId(), moveResponse.getPawn1().getPawnId()); // moves the correct pawn
    // THEN Gamestate is correct
    assertEquals(new PositionKey("1", 17), gameState.getPawn(pawn1).getCurrentTileId());
  }

  @Test
  void MoveOutOfFinishTileWhenAlreadyOnFinishTile_ByMovingBackwards() {
    // GIVEN
    Card card = TestCards.add(cardsDeck, 1, -4);
    Pawn pawn1 = TestPawns.firstPawnOn(gameState, "1", new PositionKey("1", 19));

    // WHEN
    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    // THEN response message is correct
    assertEquals(CAN_MAKE_MOVE, moveResponse.getResult());
    assertEquals(
        new PositionKey("0", 15),
        moveResponse.getMovePawn1().getLast()); // moves the pawn to the correct tile
    assertEquals(pawn1.getPawnId(), moveResponse.getPawn1().getPawnId()); // moves the correct pawn
    // THEN Gamestate is correct
    assertEquals(new PositionKey("0", 15), gameState.getPawn(pawn1).getCurrentTileId());
  }

  @Test
  void MoveOutOfFinishTileWhenAlreadyOnFinishTile_ByMovingForwards() {
    // GIVEN
    Card card = TestCards.add(cardsDeck, 1, 5);
    Pawn pawn1 = TestPawns.firstPawnOn(gameState, "1", new PositionKey("1", 18));

    // WHEN
    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    // THEN response message is correct
    assertEquals(
        new PositionKey("0", 15),
        moveResponse.getMovePawn1().getLast()); // moves the pawn to the correct tile
    assertEquals(pawn1.getPawnId(), moveResponse.getPawn1().getPawnId()); // moves the correct pawn
    // THEN Gamestate is correct
    assertEquals(new PositionKey("0", 15), gameState.getPawn(pawn1).getCurrentTileId());
  }

  @Test
  void
      MoveOnFinishTilesBackAndForthWhenAlreadyOnFinishTileAndBlockedByOwnPawns_ButRoomToMove_MoveBackwards() {
    // GIVEN
    Card card = TestCards.add(cardsDeck, 1, -5);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("1", 0), new PositionKey("1", 19));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("1", 1), new PositionKey("1", 16));

    // WHEN
    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    // THEN response message is correct
    assertEquals(
        new PositionKey("1", 18),
        moveResponse.getMovePawn1().getLast()); // moves the pawn to the correct tile
    assertEquals(pawn1.getPawnId(), moveResponse.getPawn1().getPawnId()); // moves the correct pawn
    // THEN Gamestate is correct
    assertEquals(new PositionKey("1", 18), gameState.getPawn(pawn1).getCurrentTileId());
  }

  @Test
  void
      MoveOnFinishTilesBackAndForthWhenAlreadyOnFinishTileAndBlockedByOwnPawns_ButRoomToMove_MoveForwards() {
    // pawn - x - x - pawn1
    // GIVEN
    Card card = TestCards.add(cardsDeck, 1, 5);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("1", 0), new PositionKey("1", 19));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("1", 1), new PositionKey("1", 16));

    // WHEN
    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    // THEN response message is correct
    assertEquals(
        new PositionKey("1", 18),
        moveResponse.getMovePawn1().getLast()); // moves the pawn to the correct tile
    assertEquals(pawn1.getPawnId(), moveResponse.getPawn1().getPawnId()); // moves the correct pawn
    // THEN Gamestate is correct
    assertEquals(new PositionKey("1", 18), gameState.getPawn(pawn1).getCurrentTileId());
  }

  @Test
  void whenPawnClosedInAtTile19_PositiveSteps_DontMove() {
    // x - x - pawn - pawn1
    // GIVEN
    Card card = TestCards.add(cardsDeck, 1, 5);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("1", 0), new PositionKey("1", 19));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("1", 1), new PositionKey("1", 18));

    // WHEN
    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    // THEN response message is correct
    assertEquals(CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertTrue(moveResponse.getMovePawn1().isEmpty());
    assertNull(moveResponse.getPawn1());
    // THEN Gamestate is correct
    assertEquals(new PositionKey("1", 19), gameState.getPawn(pawn1).getCurrentTileId());
  }

  @Test
  void whenPawnClosedInAtTile18_DontMove() {
    // x - x - pawn - pawn1
    // GIVEN
    Card card = TestCards.add(cardsDeck, 1, 5);
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("1", 0), new PositionKey("1", 19));
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("1", 1), new PositionKey("1", 18));
    Pawn pawn3 = TestPawns.place(gameState, new PawnId("1", 2), new PositionKey("1", 17));

    // WHEN
    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    // THEN response message is correct
    assertEquals(CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertTrue(moveResponse.getMovePawn1().isEmpty());
    assertNull(moveResponse.getPawn1());
    // THEN Gamestate is correct
    assertEquals(new PositionKey("1", 18), gameState.getPawn(pawn1).getCurrentTileId());
  }

  @Test
  void whenPawnClosedInAtTile19_NegativeSteps_DontMove() {
    // x - x - pawn - pawn1
    // GIVEN
    Card card = TestCards.add(cardsDeck, 1, -5);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("1", 0), new PositionKey("1", 19));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("1", 1), new PositionKey("1", 18));

    // WHEN
    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);
    Log.info(cardsDeck.getCardsForPlayer("1").toString());

    // THEN response message is correct
    assertEquals(CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertTrue(moveResponse.getMovePawn1().isEmpty()); // moves the pawn to the correct tile
    assertNull(moveResponse.getPawn1()); // moves the correct pawn
    // THEN Gamestate is correct
    assertEquals(new PositionKey("1", 19), gameState.getPawn(pawn1).getCurrentTileId());
  }

  @Test
  void pawnAt14_15_17_When14Takes3Steps_CannotMove() {
    // it would otherwise end up on 0,15 and be placed on its own pawn
    // GIVEN
    Card card = TestCards.add(cardsDeck, 1, 3);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("1", 1), new PositionKey("0", 14));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("1", 2), new PositionKey("0", 15));
    Pawn pawn3 = TestPawns.place(gameState, new PawnId("1", 3), new PositionKey("1", 17));

    // WHEN
    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    // THEN response message is correct
    assertEquals(CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertNull(moveResponse.getMovePawn1());
    assertNull(moveResponse.getPawn1());
    // THEN Gamestate is correct
    assertEquals(new PositionKey("0", 14), gameState.getPawn(pawn1).getCurrentTileId());
  }

  @Test
  void pawnAt14_18_When18Takes4StepsBack_CannotMove() {
    // it would otherwise end up on 0,14 and be placed on its own pawn
    // GIVEN
    Card card = TestCards.add(cardsDeck, 1, -4);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("1", 1), new PositionKey("1", 18));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("1", 2), new PositionKey("0", 14));

    // WHEN
    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    // THEN response message is correct
    assertEquals(CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertNull(moveResponse.getMovePawn1());
    assertNull(moveResponse.getPawn1());
    // THEN Gamestate is correct
    assertEquals(new PositionKey("1", 18), gameState.getPawn(pawn1).getCurrentTileId());
  }

  @Test
  void pawnMoves_ToFinish_AnimateToRightTile_BugFix() {
    // setup
    gameState.tearDown();
    TestGames.withPlayers(gameState, 3);

    // GIVEN
    Card card = TestCards.add(cardsDeck, 2, 10);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("2", 1), new PositionKey("1", 7));
    /* The existence of the second pawn at a position of >7 causes the first pawn to not go into the finish and moves to (1,3)*/
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("2", 2), new PositionKey("2", 8));

    // WHEN
    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    // THEN
    assertEquals(CAN_MAKE_MOVE, moveResponse.getResult());
    assertEquals(new PositionKey("2", 17), moveResponse.getMovePawn1().getLast());
  }
}
