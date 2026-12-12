package adg.keezen.moves;

import static com.adg.openapi.model.MoveResult.CAN_MAKE_MOVE;
import static org.junit.Assert.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

import adg.keezen.CardsDeckInterface;
import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.keezen.TestCards;
import adg.keezen.TestGames;
import adg.keezen.TestMoves;
import adg.keezen.TestPawns;
import adg.keezen.TestTurns;
import adg.processing.ProcessOnSwitch;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveRequest;
import com.adg.openapi.model.MoveResponse;
import com.adg.openapi.model.MoveResult;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.PositionKey;
import com.adg.openapi.model.TempMessageType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MovingOnSwitchTest {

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

  @Test
  void aSwitch_passesTheTurn() {
    // GIVEN
    Card card = TestCards.replaceFirstWithJack(cardsDeck, 0);
    String playerId = "0";
    PositionKey tileId1 = new PositionKey(playerId, 5);
    PositionKey tileId2 = new PositionKey("1", 3);
    Pawn pawn1 = TestPawns.firstPawnOn(gameState, playerId, tileId1);
    Pawn pawn2 = TestPawns.firstPawnOn(gameState, "1", tileId2);

    // WHEN
    MoveRequest moveMessage = TestMoves.switchPawns(pawn1, pawn2, card);
    ProcessOnSwitch.process(gameState, moveMessage, moveResponse);

    // THEN
    assertEquals("1", gameState.getPlayerIdTurn());
  }

  @Test
  void aSwitchWithTheLastCard_passesTheTurn() {
    // GIVEN
    String playerId = "0";
    PositionKey tileId1 = new PositionKey(playerId, 5);
    PositionKey tileId2 = new PositionKey("1", 3);
    Pawn pawn1 = TestPawns.firstPawnOn(gameState, playerId, tileId1);
    Pawn pawn2 = TestPawns.firstPawnOn(gameState, "1", tileId2);

    for (int i = 0; i < 4; i++) {
      TestTurns.playATurn(gameState, cardsDeck, "0");
      TestTurns.playATurn(gameState, cardsDeck, "1");
      TestTurns.playATurn(gameState, cardsDeck, "2");
    }

    Card card = TestCards.replaceFirstWithJack(cardsDeck, 0);

    // WHEN
    MoveRequest moveMessage = TestMoves.switchPawns(pawn1, pawn2, card);
    ProcessOnSwitch.process(gameState, moveMessage, moveResponse);

    // THEN
    assertEquals("1", gameState.getPlayerIdTurn());
  }

  @Test
  void switchPawnsOnNormalTiles_SelectedOwnPawnFirst() {
    // GIVEN
    Card card = TestCards.replaceFirstWithJack(cardsDeck, 0);
    String playerId = "0";
    PositionKey tileId1 = new PositionKey(playerId, 5);
    PositionKey tileId2 = new PositionKey("1", 3);
    Pawn pawn1 = TestPawns.firstPawnOn(gameState, playerId, tileId1);
    Pawn pawn2 = TestPawns.firstPawnOn(gameState, "1", tileId2);

    // WHEN
    MoveRequest moveMessage = TestMoves.switchPawns(pawn1, pawn2, card);
    ProcessOnSwitch.process(gameState, moveMessage, moveResponse);

    // THEN
    assertEquals(tileId2, moveResponse.getMovePawn1().getLast());
    assertEquals(tileId1, moveResponse.getMovePawn2().getLast());
    assertEquals(tileId2, gameState.getPawn(pawn1).getCurrentTileId());
    assertEquals(tileId1, gameState.getPawn(pawn2).getCurrentTileId());
  }

  @Test
  void switchPawnsOnNormalTiles_SelectedOtherPawnFirst() {
    // GIVEN
    String playerId = "0";
    Card card = TestCards.replaceFirstWithJack(cardsDeck, 0);
    PositionKey tileId1 = new PositionKey(playerId, 5);
    PositionKey tileId2 = new PositionKey("1", 3);
    Pawn pawn1 = TestPawns.firstPawnOn(gameState, playerId, tileId1);
    Pawn pawn2 = TestPawns.firstPawnOn(gameState, "1", tileId2);

    // WHEN
    MoveRequest moveMessage = TestMoves.switchPawns(pawn1, pawn2, card);
    ProcessOnSwitch.process(gameState, moveMessage, moveResponse);

    // THEN
    assertEquals(tileId2, moveResponse.getMovePawn1().getLast());
    assertEquals(tileId1, moveResponse.getMovePawn2().getLast());
    assertEquals(tileId2, gameState.getPawn(pawn1).getCurrentTileId());
    assertEquals(tileId1, gameState.getPawn(pawn2).getCurrentTileId());
  }

  @Test
  void aPlayerCannotSwitch_otherPlayersPawns() {
    // GIVEN
    String playerId = "0";
    Card card = TestCards.replaceFirstWithJack(cardsDeck, 0);
    TestCards.replaceFirstWithJack(cardsDeck, 2); // player 2 holds a Jack too: not why it fails
    PositionKey tileId1 = new PositionKey(playerId, 5);
    PositionKey tileId2 = new PositionKey("1", 3);
    Pawn pawn1 = TestPawns.firstPawnOn(gameState, playerId, tileId1);
    Pawn pawn2 = TestPawns.firstPawnOn(gameState, "1", tileId2);

    // WHEN
    MoveRequest moveMessage = TestMoves.switchPawns(pawn1, pawn2, card);
    moveMessage.setPlayerId("2"); // player 2 plays it, with pawns of players 0 and 1
    ProcessOnSwitch.process(gameState, moveMessage, moveResponse);

    // THEN
    assertEquals(MoveResult.CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertTrue(moveResponse.getMovePawn1().isEmpty());
    assertTrue(moveResponse.getMovePawn2().isEmpty());
    assertEquals(tileId1, gameState.getPawn(pawn1).getCurrentTileId());
    assertEquals(tileId2, gameState.getPawn(pawn2).getCurrentTileId());
  }

  /** Nothing moves, and the response shows no walks. */
  @ParameterizedTest(name = "{0}")
  @CsvSource({
    "not a pawn in the nest,                       0, -1, 1, 3",
    "not a pawn in the finish,                     0, 16, 1, 3",
    "not an opponent on its own start tile,        0,  4, 1, 0",
    "not two of the player's own pawns,            0,  4, 0, 2",
  })
  void aJackCannotSwitch(String which, String moverSection, int moverTile, String otherOwner,
      int otherTile) {
    PositionKey moverFrom = new PositionKey(moverSection, moverTile);
    PositionKey otherFrom = new PositionKey(otherOwner, otherTile);
    Card jack = TestCards.replaceFirstWithJack(cardsDeck, 0);
    Pawn mover = TestPawns.place(gameState, new PawnId("0", 0), moverFrom);
    Pawn other = TestPawns.place(gameState, new PawnId(otherOwner, 1), otherFrom);

    ProcessOnSwitch.process(gameState, TestMoves.switchPawns(mover, other, jack), moveResponse);

    assertEquals(MoveResult.CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertTrue(moveResponse.getMovePawn1().isEmpty());
    assertTrue(moveResponse.getMovePawn2().isEmpty());
    assertEquals(moverFrom, gameState.getPawn(mover).getCurrentTileId());
    assertEquals(otherFrom, gameState.getPawn(other).getCurrentTileId());
  }

  @Test
  void aPawnOnItsOwnStartTile_canBeSwitched() {
    // GIVEN
    String playerId = "0";
    Card card = TestCards.replaceFirstWithJack(cardsDeck, 0);
    PositionKey tileId1 = new PositionKey(playerId, 0);
    PositionKey tileId2 = new PositionKey("1", 5);
    Pawn pawn1 = TestPawns.firstPawnOn(gameState, playerId, tileId1);
    Pawn pawn2 = TestPawns.firstPawnOn(gameState, "1", tileId2);

    // WHEN
    MoveRequest moveMessage = TestMoves.switchPawns(pawn1, pawn2, card);
    ProcessOnSwitch.process(gameState, moveMessage, moveResponse);

    // THEN
    assertEquals(CAN_MAKE_MOVE, moveResponse.getResult());
    assertEquals(tileId2, moveResponse.getMovePawn1().getLast());
    assertEquals(tileId1, moveResponse.getMovePawn2().getLast());
    assertEquals(tileId2, gameState.getPawn(pawn1).getCurrentTileId());
    assertEquals(tileId1, gameState.getPawn(pawn2).getCurrentTileId());
  }

  @Test
  void anOpponentOnSomeoneElsesStartTile_canBeSwitched() {
    // GIVEN green(0) has a pawn on the board, red(2) sits on blue's(1) start tile (1,0)
    String green = "0";
    Card card = TestCards.replaceFirstWithJack(cardsDeck, 0);
    PositionKey greenTile = new PositionKey(green, 5);
    PositionKey redOnBlueStart = new PositionKey("1", 0);
    Pawn greenPawn = TestPawns.place(gameState, new PawnId(green, 0), greenTile);
    Pawn redPawn = TestPawns.place(gameState, new PawnId("2", 0), redOnBlueStart);

    // WHEN green plays a Jack to switch with the red pawn (not on its OWN start)
    MoveRequest moveMessage = TestMoves.switchPawns(greenPawn, redPawn, card);
    ProcessOnSwitch.process(gameState, moveMessage, moveResponse);

    // THEN the switch is allowed
    assertEquals(CAN_MAKE_MOVE, moveResponse.getResult());
  }

  @Test
  void aSwitch_playsTheJack_andPassesTheTurn() {
    Card card = TestCards.replaceFirstWithJack(cardsDeck, 0);
    Pawn pawn1 = TestPawns.firstPawnOn(gameState, "0", new PositionKey("0", 12));
    Pawn pawn2 = TestPawns.firstPawnOn(gameState, "1", new PositionKey("0", 5));
    assertEquals(5, cardsDeck.getCardsForPlayer("0").size());

    MoveRequest moveMessage = TestMoves.switchPawns(pawn1, pawn2, card);
    ProcessOnSwitch.process(gameState, moveMessage, moveResponse);

    assertEquals(4, cardsDeck.getCardsForPlayer("0").size());
    assertEquals("1", gameState.getPlayerIdTurn());
  }

  @Test
  void aCheckedSwitch_keepsTheJack_andTheTurn() {
    Card card = TestCards.replaceFirstWithJack(cardsDeck, 0);
    Pawn pawn1 = TestPawns.firstPawnOn(gameState, "0", new PositionKey("0", 12));
    Pawn pawn2 = TestPawns.firstPawnOn(gameState, "1", new PositionKey("0", 5));
    assertEquals(5, cardsDeck.getCardsForPlayer("0").size());

    MoveRequest moveMessage = TestMoves.switchPawns(pawn1, pawn2, card);
    moveMessage.setTempMessageType(TempMessageType.CHECK_MOVE);
    ProcessOnSwitch.process(gameState, moveMessage, moveResponse);

    assertEquals(5, cardsDeck.getCardsForPlayer("0").size());
    assertEquals("0", gameState.getPlayerIdTurn());
  }
}
