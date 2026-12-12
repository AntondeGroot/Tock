package adg.keezen.moves;

import static com.adg.openapi.model.MoveRejectionReason.CANNOT_PASS_START_TILE;
import static com.adg.openapi.model.MoveRejectionReason.DESTINATION_OCCUPIED_BY_OWN_PAWN;
import static com.adg.openapi.model.MoveRejectionReason.MUST_MOVE_EXACT_STEPS;
import static com.adg.openapi.model.MoveRejectionReason.PAWN_CLOSED_IN_FINISH;
import static com.adg.openapi.model.MoveRejectionReason.START_TILE_OCCUPIED;
import static com.adg.openapi.model.MoveResult.CANNOT_MAKE_MOVE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import adg.keezen.CardsDeckInterface;
import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.keezen.TestCards;
import adg.keezen.TestGames;
import adg.keezen.TestMoves;
import adg.keezen.TestPawns;
import adg.processing.ProcessOnBoard;
import adg.processing.ProcessOnMove;
import adg.processing.ProcessOnSplit;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveRequest;
import com.adg.openapi.model.MoveResponse;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.PositionKey;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * A refused move names the tile that stops it, so the move preview can mark that tile red. Only a
 * tile with a pawn on it is named: a wall (the end of the finish lane) has nothing to point at.
 *
 * <p>Board layout (8 players): section "0" tiles 0-15 → "1" tiles 0-15 → ... Player "1"'s finish
 * is (1,16)-(1,19), reached from section "0".
 */
class BlockedTileTest {

  private MoveResponse moveResponse;

  private GameState gameState;
  private CardsDeckInterface cardsDeck;

  @BeforeEach
  void setUp() {
    GameSession engine = new GameSession();
    gameState = engine.getGameState();
    cardsDeck = engine.getCardsDeck();
    TestGames.withPlayers(gameState, 8);
    moveResponse = new MoveResponse();
  }

  @AfterEach
  void tearDown() {
    gameState.tearDown();
    cardsDeck.reset();
  }

  private void move(Pawn pawn, Card card) {
    MoveRequest moveMessage = TestMoves.move(pawn, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);
  }

  // ── Passing a start tile with exact steps ─────────────────────────────────

  @Test
  void exactSteps_ForwardPastABlockade_NamesTheBlockade() {
    // GIVEN pawn at (0,15) + 2, and player 1's pawn on its own start tile (1,0)
    gameState.setExactMoveRequired(true);
    Card card = TestCards.add(cardsDeck, 0, 2);
    Pawn pawn = TestPawns.firstPawnOn(gameState, "0", new PositionKey("0", 15));
    TestPawns.firstPawnOn(gameState, "1", new PositionKey("1", 0));

    // WHEN
    move(pawn, card);

    // THEN
    assertEquals(CANNOT_PASS_START_TILE, moveResponse.getRejectionReason());
    assertEquals(new PositionKey("1", 0), moveResponse.getBlockedTile());
  }

  @Test
  void exactSteps_BackwardPastABlockade_NamesTheBlockade() {
    // GIVEN pawn at (1,2) - 4, and player 1's pawn on its own start tile (1,0)
    gameState.setExactMoveRequired(true);
    Card card = TestCards.add(cardsDeck, 0, -4);
    Pawn pawn = TestPawns.firstPawnOn(gameState, "0", new PositionKey("1", 2));
    TestPawns.firstPawnOn(gameState, "1", new PositionKey("1", 0));

    // WHEN
    move(pawn, card);

    // THEN
    assertEquals(CANNOT_PASS_START_TILE, moveResponse.getRejectionReason());
    assertEquals(new PositionKey("1", 0), moveResponse.getBlockedTile());
  }

  @Test
  void exactSteps_BackwardOntoABlockade_NamesTheBlockade() {
    // GIVEN pawn at (1,4) - 4 would land exactly on (1,0), where player 1's pawn stands
    gameState.setExactMoveRequired(true);
    Card card = TestCards.add(cardsDeck, 0, -4);
    Pawn pawn = TestPawns.firstPawnOn(gameState, "0", new PositionKey("1", 4));
    TestPawns.firstPawnOn(gameState, "1", new PositionKey("1", 0));

    // WHEN
    move(pawn, card);

    // THEN
    assertEquals(CANNOT_PASS_START_TILE, moveResponse.getRejectionReason());
    assertEquals(new PositionKey("1", 0), moveResponse.getBlockedTile());
  }

  // ── Landing on a start tile ───────────────────────────────────────────────

  @Test
  void backwardOntoBlockade_TurnAroundTileAlsoTaken_NamesTheBlockade() {
    // GIVEN pawn at (0,4) - 4: the blockade on (0,0) would turn it around to (0,2), but an own
    // pawn stands there too
    Card card = TestCards.add(cardsDeck, 0, -4);
    Pawn pawn = TestPawns.place(gameState, new PawnId("0", 1), new PositionKey("0", 4));
    TestPawns.place(gameState, new PawnId("0", 2), new PositionKey("0", 0));
    TestPawns.place(gameState, new PawnId("0", 3), new PositionKey("0", 2));

    // WHEN
    move(pawn, card);

    // THEN
    assertEquals(CANNOT_PASS_START_TILE, moveResponse.getRejectionReason());
    assertEquals(new PositionKey("0", 0), moveResponse.getBlockedTile());
  }

  @Test
  void backwardOntoOwnPawnOnAnotherPlayersStartTile_NamesThatTile() {
    // GIVEN player 1's pawn at (0,4) - 4, and another of its pawns on (0,0): not a blockade, since
    // the tile is player 0's, but still a tile it may not land on
    Card card = TestCards.add(cardsDeck, 1, -4);
    Pawn pawn = TestPawns.place(gameState, new PawnId("1", 1), new PositionKey("0", 4));
    TestPawns.place(gameState, new PawnId("1", 2), new PositionKey("0", 0));

    // WHEN
    move(pawn, card);

    // THEN
    assertEquals(DESTINATION_OCCUPIED_BY_OWN_PAWN, moveResponse.getRejectionReason());
    assertEquals(new PositionKey("0", 0), moveResponse.getBlockedTile());
  }

  @Test
  void forwardAcrossSectionOntoOwnPawn_NamesThatTile() {
    // GIVEN player 1's pawn at (7,11) + 5 lands on (0,0), where another of its pawns stands
    Card card = TestCards.add(cardsDeck, 1, 5);
    Pawn pawn = TestPawns.place(gameState, new PawnId("1", 1), new PositionKey("7", 11));
    TestPawns.place(gameState, new PawnId("1", 2), new PositionKey("0", 0));

    // WHEN
    move(pawn, card);

    // THEN
    assertEquals(DESTINATION_OCCUPIED_BY_OWN_PAWN, moveResponse.getRejectionReason());
    assertEquals(new PositionKey("0", 0), moveResponse.getBlockedTile());
  }

  @Test
  void comingOutOfTheNestOntoOwnPawn_NamesTheStartTile() {
    // GIVEN an ace, and another of player 0's pawns already on its start tile
    Card ace = TestCards.replaceFirstWithAce(cardsDeck, 0);
    Pawn pawn = TestPawns.place(gameState, new PawnId("0", 0), new PositionKey("0", -1));
    TestPawns.place(gameState, new PawnId("0", 1), new PositionKey("0", 0));

    // WHEN
    MoveRequest moveMessage = TestMoves.move(pawn, ace);
    ProcessOnBoard.process(gameState, moveMessage, moveResponse);

    // THEN
    assertEquals(START_TILE_OCCUPIED, moveResponse.getRejectionReason());
    assertEquals(new PositionKey("0", 0), moveResponse.getBlockedTile());
  }

  // ── In the finish lane ────────────────────────────────────────────────────

  @Test
  void tightlyClosedIn_MovingForward_NamesThePawnAhead() {
    // GIVEN pawn at (1,18) between own pawns on (1,17) and (1,19)
    Card card = TestCards.add(cardsDeck, 1, 1);
    Pawn pawn = TestPawns.place(gameState, new PawnId("1", 0), new PositionKey("1", 18));
    TestPawns.place(gameState, new PawnId("1", 1), new PositionKey("1", 17));
    TestPawns.place(gameState, new PawnId("1", 2), new PositionKey("1", 19));

    // WHEN
    move(pawn, card);

    // THEN
    assertEquals(PAWN_CLOSED_IN_FINISH, moveResponse.getRejectionReason());
    assertEquals(new PositionKey("1", 19), moveResponse.getBlockedTile());
  }

  @Test
  void tightlyClosedIn_MovingBackward_NamesThePawnBehind() {
    // GIVEN pawn at (1,18) between own pawns on (1,17) and (1,19)
    Card card = TestCards.add(cardsDeck, 1, -4);
    Pawn pawn = TestPawns.place(gameState, new PawnId("1", 0), new PositionKey("1", 18));
    TestPawns.place(gameState, new PawnId("1", 1), new PositionKey("1", 17));
    TestPawns.place(gameState, new PawnId("1", 2), new PositionKey("1", 19));

    // WHEN
    move(pawn, card);

    // THEN
    assertEquals(PAWN_CLOSED_IN_FINISH, moveResponse.getRejectionReason());
    assertEquals(new PositionKey("1", 17), moveResponse.getBlockedTile());
  }

  @Test
  void tightlyClosedIn_AgainstTheEndOfTheLane_NamesNoTile() {
    // GIVEN pawn at (1,19) with an own pawn on (1,18): the only thing ahead is the wall
    Card card = TestCards.add(cardsDeck, 1, 2);
    Pawn pawn = TestPawns.place(gameState, new PawnId("1", 0), new PositionKey("1", 19));
    TestPawns.place(gameState, new PawnId("1", 1), new PositionKey("1", 18));

    // WHEN
    move(pawn, card);

    // THEN
    assertEquals(PAWN_CLOSED_IN_FINISH, moveResponse.getRejectionReason());
    assertNull(moveResponse.getBlockedTile());
  }

  @Test
  void exactSteps_InFinish_BouncingBackward_NamesTheNearestPawnBehind() {
    // GIVEN pawn at (1,19) - 5 with an own pawn on (1,16): it would bounce off that pawn
    gameState.setExactMoveRequired(true);
    Card card = TestCards.add(cardsDeck, 1, -5);
    Pawn pawn = TestPawns.place(gameState, new PawnId("1", 0), new PositionKey("1", 19));
    TestPawns.place(gameState, new PawnId("1", 1), new PositionKey("1", 16));

    // WHEN
    move(pawn, card);

    // THEN
    assertEquals(PAWN_CLOSED_IN_FINISH, moveResponse.getRejectionReason());
    assertEquals(new PositionKey("1", 16), moveResponse.getBlockedTile());
  }

  @Test
  void exactSteps_InFinish_BouncingForwardOffAPawn_NamesThatPawn() {
    // GIVEN pawn at (1,16) + 3 with an own pawn on (1,19): it can only reach (1,18)
    gameState.setExactMoveRequired(true);
    Card card = TestCards.add(cardsDeck, 1, 3);
    Pawn pawn = TestPawns.place(gameState, new PawnId("1", 0), new PositionKey("1", 16));
    TestPawns.place(gameState, new PawnId("1", 1), new PositionKey("1", 19));

    // WHEN
    move(pawn, card);

    // THEN
    assertEquals(MUST_MOVE_EXACT_STEPS, moveResponse.getRejectionReason());
    assertEquals(new PositionKey("1", 19), moveResponse.getBlockedTile());
  }

  @Test
  void exactSteps_InFinish_BouncingForwardOffTheWall_NamesNoTile() {
    // GIVEN pawn at (1,18) + 3: it would bounce off the end of the lane
    gameState.setExactMoveRequired(true);
    Card card = TestCards.add(cardsDeck, 1, 3);
    Pawn pawn = TestPawns.place(gameState, new PawnId("1", 0), new PositionKey("1", 18));

    // WHEN
    move(pawn, card);

    // THEN
    assertEquals(MUST_MOVE_EXACT_STEPS, moveResponse.getRejectionReason());
    assertNull(moveResponse.getBlockedTile());
  }

  // ── A 7-split passes on the tile of the half that is refused ──────────────

  @Test
  void split_FirstPawnLandsOnOwnPawn_NamesThatTile() {
    // GIVEN pawn A (0,1) + 3 lands on (0,4), where an own pawn stands; pawn B (0,8) + 4 is fine
    Card seven = TestCards.replaceFirstWithSeven(cardsDeck, 0);
    Pawn pawnA = TestPawns.place(gameState, new PawnId("0", 0), new PositionKey("0", 1));
    Pawn pawnB = TestPawns.place(gameState, new PawnId("0", 1), new PositionKey("0", 8));
    TestPawns.place(gameState, new PawnId("0", 2), new PositionKey("0", 4));

    // WHEN
    MoveRequest moveMessage = TestMoves.split(pawnA, 3, pawnB, 4, seven);
    ProcessOnSplit.process(gameState, moveMessage, moveResponse);

    // THEN
    assertEquals(CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertEquals(new PositionKey("0", 4), moveResponse.getBlockedTile());
  }

  @Test
  void split_SecondPawnLandsWhereTheFirstJustWent_NamesThatTile() {
    // GIVEN pawn A (0,1) + 3 → (0,4); pawn B (0,0) + 4 would land there too, checked on the board
    // as it is once pawn A has moved
    Card seven = TestCards.replaceFirstWithSeven(cardsDeck, 0);
    Pawn pawnA = TestPawns.place(gameState, new PawnId("0", 0), new PositionKey("0", 1));
    Pawn pawnB = TestPawns.place(gameState, new PawnId("0", 1), new PositionKey("0", 0));

    // WHEN
    MoveRequest moveMessage = TestMoves.split(pawnA, 3, pawnB, 4, seven);
    ProcessOnSplit.process(gameState, moveMessage, moveResponse);

    // THEN
    assertEquals(CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertEquals(new PositionKey("0", 4), moveResponse.getBlockedTile());
  }
}
