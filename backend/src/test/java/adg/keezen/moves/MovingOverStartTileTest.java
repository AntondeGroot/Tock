package adg.keezen.moves;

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
import com.adg.openapi.model.MoveResult;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.PositionKey;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MovingOverStartTileTest {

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
   * Where a move ends that reaches a start tile. A start tile is blockaded by its owner's pawn: a
   * pawn cannot pass it, and turns back for the steps it has left. A pawn of anyone else on a start
   * tile blocks nothing. Pawns are "player#pawn", tiles "section/tile".
   */
  @ParameterizedTest(name = "{0}")
  @CsvSource({
    "forward into a blockade turns back (2 steps),            0#0,  0/15, 1#0, 1/0,   2,  0/13",
    "forward into a blockade turns back (5 steps),            0#0,  0/14, 1#0, 1/0,   5,  0/11",
    "forward into a blockade turns back (12 steps),           1#0,  7/10, 0#0, 0/0,  12,  7/8",
    "forward onto a blockade ends on tile 14,                 1#1,  7/11, 0#2, 0/0,   5,  7/14",
    "backward into a blockade turns forward,                  1#0,  0/3,  0#0, 0/0,  -5,  0/4",
    "backward into a blockade further on turns forward,       0#0,  1/2,  1#0, 1/0,  -4,  1/4",
    "backward onto a blockade ends on tile 2,                 1#0,  0/3,  0#0, 0/0,  -3,  0/2",
    "backward onto its own blockade ends on tile 2,           0#1,  0/4,  0#2, 0/0,  -4,  0/2",
    "backward over its own start tile held by another player, 1#0,  1/2,  0#0, 1/0,  -4,  0/14",
    "forward over a start tile held by its own pawn,          2#1,  0/14, 2#2, 1/0,   5,  1/3",
    "backward over a start tile held by its own pawn,         2#1,  1/2,  2#2, 1/0,  -4,  0/14",
    "forward over a start tile held by a third player,        2#1,  0/14, 0#2, 1/0,   5,  1/3",
    "backward over a start tile held by a third player,       2#1,  1/2,  0#2, 1/0,  -4,  0/14",
    "backward onto its own empty start tile,                  1#0,  1/1,     ,    ,  -1,  1/0",
    "forward onto the next player's empty start tile,         1#0,  1/15,    ,    ,   1,  2/0",
    "backward off another player's start tile,                0#0,  1/0,     ,    ,  -1,  0/15",
    "backward off its own start tile into the last section,   0#0,  0/0,     ,    ,  -4,  7/12",
  })
  void aMoveReachingAStartTile_endsOn(String situation, String mover, String from, String other,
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

  /** "0#1": pawn 1 of player 0. */
  private static PawnId pawnId(String text) {
    String[] parts = text.split("#");
    return new PawnId(parts[0], Integer.parseInt(parts[1]));
  }

  /** "7/11": tile 11 of section 7. */
  private static PositionKey tile(String text) {
    String[] parts = text.split("/");
    return new PositionKey(parts[0], Integer.parseInt(parts[1]));
  }

  // Without "exact steps" the blockade only turns the pawn around: the move is allowed, so there is
  // nothing to warn about, and the blockade must not be marked as blocking it.
  @Test
  void bouncingOffABlockade_IsAllowed_SoNoTileIsMarkedAsBlocked() {
    // GIVEN
    Card card = TestCards.add(cardsDeck, 0, 2);
    Pawn pawn1 = TestPawns.firstPawnOn(gameState, "0", new PositionKey("0", 15));
    TestPawns.firstPawnOn(gameState, "1", new PositionKey("1", 0));

    // WHEN
    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    // THEN
    assertEquals(CAN_MAKE_MOVE, moveResponse.getResult());
    assertNull(moveResponse.getBlockedTile());
  }

  @Test
  void aPawnInTheNest_cannotMoveOnSteps() {
    Card card = TestCards.add(cardsDeck, 1, 10);
    Pawn pawn1 = TestPawns.firstPawnOn(gameState, "1", new PositionKey("1", -2));

    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    assertEquals(MoveResult.CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertTrue(moveResponse.getMovePawn1().isEmpty());
    assertNull(moveResponse.getPawn1());
    assertEquals(new PositionKey("1", -2), gameState.getPawn(pawn1).getCurrentTileId());
  }

  @Test
  void landingBackwardOnAnOwnPawnOnSomeonesStartTile_isRefused() {
    Card card = TestCards.add(cardsDeck, 1, -4);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("1", 1), new PositionKey("0", 4));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("1", 2), new PositionKey("0", 0));

    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    assertNull(moveResponse.getPawn1());
    assertEquals(MoveResult.CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertEquals(new PositionKey("0", 4), gameState.getPawn(pawn1).getCurrentTileId());
  }

  @Test
  void turningForwardAtABlockadeOntoAnOwnPawn_isRefused() {
    Card card = TestCards.add(cardsDeck, 0, -4);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("0", 1), new PositionKey("0", 4));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("0", 2), new PositionKey("0", 0));
    Pawn pawn3 = TestPawns.place(gameState, new PawnId("0", 3), new PositionKey("0", 2));

    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    assertTrue(moveResponse.getMovePawn1().isEmpty());
    assertEquals(MoveResult.CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertEquals(new PositionKey("0", 4), gameState.getPawn(pawn1).getCurrentTileId());
  }

  @Test
  void landingForwardOnAnOwnPawnOnSomeonesStartTile_isRefused() {
    Card card = TestCards.add(cardsDeck, 1, 5);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("1", 1), new PositionKey("7", 11));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("1", 2), new PositionKey("0", 0));

    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    assertNull(moveResponse.getPawn1());
    assertEquals(MoveResult.CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertEquals(new PositionKey("7", 11), gameState.getPawn(pawn1).getCurrentTileId());
  }

  @Test
  void turningBackAtABlockadeOntoAnOwnPawn_isRefused() {
    Card card = TestCards.add(cardsDeck, 1, 5);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("1", 1), new PositionKey("7", 11));
    Pawn pawn2 = TestPawns.firstPawnOn(gameState, "0", new PositionKey("0", 0));
    Pawn pawn3 = TestPawns.place(gameState, new PawnId("1", 2), new PositionKey("7", 14));

    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    assertTrue(moveResponse.getMovePawn1().isEmpty());
    assertEquals(MoveResult.CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertEquals(new PositionKey("7", 11), gameState.getPawn(pawn1).getCurrentTileId());
  }
}
