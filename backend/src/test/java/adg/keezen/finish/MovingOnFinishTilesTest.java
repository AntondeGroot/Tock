package adg.keezen.finish;

import static adg.keezen.BoardNotation.pawnId;
import static adg.keezen.BoardNotation.tile;
import static com.adg.openapi.model.MoveResult.CANNOT_MAKE_MOVE;
import static com.adg.openapi.model.MoveResult.CAN_MAKE_MOVE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import adg.keezen.CardsDeckInterface;
import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.keezen.TestCards;
import adg.keezen.TestGames;
import adg.keezen.TestMoves;
import adg.keezen.TestPawns;
import adg.processing.ProcessOnMove;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveRequest;
import com.adg.openapi.model.MoveResponse;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.PositionKey;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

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

  /**
   * Where a move into, in or out of player 1's finish lane (1/16 to 1/19) ends. A pawn that runs
   * into the end of the lane, or into an own pawn, turns back for the steps it has left. Pawns are
   * "player#pawn", tiles "section/tile".
   */
  @ParameterizedTest(name = "{0}")
  @CsvSource({
    "from the last section into the finish,             1#0, 0/14,    ,     ,  3, 1/17",
    "further into the finish,                           1#0, 1/16,    ,     ,  3, 1/19",
    "backward in the finish,                            1#0, 1/19,    ,     , -2, 1/17",
    "one tile backward in the finish,                   1#0, 1/18,    ,     , -1, 1/17",
    "forward into the wall turns back,                  1#0, 1/18,    ,     ,  3, 1/17",
    "backward out of the finish,                        1#0, 1/19,    ,     , -4, 0/15",
    "forward into the wall turns back out of the lane,  1#0, 1/18,    ,     ,  5, 0/15",
    "backward into an own pawn turns forward,           1#0, 1/19, 1#1, 1/16, -5, 1/18",
    "forward between the wall and an own pawn,          1#0, 1/19, 1#1, 1/16,  5, 1/18",
  })
  void aMoveInTheFinish_endsOn(String situation, String mover, String from, String other,
      String otherAt, int steps, String landing) {
    PawnId moverId = pawnId(mover);
    Card card = TestCards.add(cardsDeck, Integer.parseInt(moverId.getPlayerId()), steps);
    Pawn pawn = TestPawns.place(gameState, moverId, tile(from));
    if (other != null) TestPawns.place(gameState, pawnId(other), tile(otherAt));

    ProcessOnMove.process(gameState, TestMoves.move(pawn, card), moveResponse);

    assertEquals(CAN_MAKE_MOVE, moveResponse.getResult());
    assertEquals(moverId, moveResponse.getPawn1().getPawnId());
    assertEquals(tile(landing), moveResponse.getMovePawn1().getLast());
    assertEquals(tile(landing), gameState.getPawn(pawn).getCurrentTileId());
  }

  @Test
  void aPawnAtTheEndOfTheFinish_blockedByAnOwnPawn_cannotMoveForward() {
    // x - x - pawn - pawn1
    Card card = TestCards.add(cardsDeck, 1, 5);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("1", 0), new PositionKey("1", 19));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("1", 1), new PositionKey("1", 18));

    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    assertEquals(CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertTrue(moveResponse.getMovePawn1().isEmpty());
    assertNull(moveResponse.getPawn1());
    assertEquals(new PositionKey("1", 19), gameState.getPawn(pawn1).getCurrentTileId());
  }

  @Test
  void aPawnBetweenOwnPawnsInTheFinish_cannotMove() {
    // x - x - pawn - pawn1
    Card card = TestCards.add(cardsDeck, 1, 5);
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("1", 0), new PositionKey("1", 19));
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("1", 1), new PositionKey("1", 18));
    Pawn pawn3 = TestPawns.place(gameState, new PawnId("1", 2), new PositionKey("1", 17));

    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    assertEquals(CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertTrue(moveResponse.getMovePawn1().isEmpty());
    assertNull(moveResponse.getPawn1());
    assertEquals(new PositionKey("1", 18), gameState.getPawn(pawn1).getCurrentTileId());
  }

  @Test
  void aPawnAtTheEndOfTheFinish_blockedByAnOwnPawn_cannotMoveBackward() {
    // x - x - pawn - pawn1
    Card card = TestCards.add(cardsDeck, 1, -5);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("1", 0), new PositionKey("1", 19));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("1", 1), new PositionKey("1", 18));

    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    assertEquals(CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertTrue(moveResponse.getMovePawn1().isEmpty());
    assertNull(moveResponse.getPawn1());
    assertEquals(new PositionKey("1", 19), gameState.getPawn(pawn1).getCurrentTileId());
  }

  @Test
  void aPawnTurnedBackOutOfTheFinish_ontoAnOwnPawn_isRefused() {
    // it would otherwise end up on 0,15 and be placed on its own pawn
    Card card = TestCards.add(cardsDeck, 1, 3);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("1", 1), new PositionKey("0", 14));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("1", 2), new PositionKey("0", 15));
    Pawn pawn3 = TestPawns.place(gameState, new PawnId("1", 3), new PositionKey("1", 17));

    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    assertEquals(CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertNull(moveResponse.getMovePawn1());
    assertNull(moveResponse.getPawn1());
    assertEquals(new PositionKey("0", 14), gameState.getPawn(pawn1).getCurrentTileId());
  }

  @Test
  void aPawnBackingOutOfTheFinish_ontoAnOwnPawn_isRefused() {
    // it would otherwise end up on 0,14 and be placed on its own pawn
    Card card = TestCards.add(cardsDeck, 1, -4);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("1", 1), new PositionKey("1", 18));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("1", 2), new PositionKey("0", 14));

    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    assertEquals(CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertNull(moveResponse.getMovePawn1());
    assertNull(moveResponse.getPawn1());
    assertEquals(new PositionKey("1", 18), gameState.getPawn(pawn1).getCurrentTileId());
  }

  @Test
  void aPawnWalksIntoItsFinish_pastAnOwnPawnFurtherOnTheBoard() {
    gameState.tearDown();
    TestGames.withPlayers(gameState, 3);

    Card card = TestCards.add(cardsDeck, 2, 10);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("2", 1), new PositionKey("1", 7));
    // Regression: an own pawn further along the board once kept this one out of its finish
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("2", 2), new PositionKey("2", 8));

    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    // THEN
    assertEquals(CAN_MAKE_MOVE, moveResponse.getResult());
    assertEquals(new PositionKey("2", 17), moveResponse.getMovePawn1().getLast());
  }
}
