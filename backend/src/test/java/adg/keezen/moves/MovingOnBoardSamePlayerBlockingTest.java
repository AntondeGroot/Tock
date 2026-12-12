package adg.keezen.moves;

import static com.adg.openapi.model.MoveRejectionReason.DESTINATION_OCCUPIED_BY_OWN_PAWN;
import static com.adg.openapi.model.MoveResult.CANNOT_MAKE_MOVE;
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

class MovingOnBoardSamePlayerBlockingTest {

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
  void twoPawnsOnePlayer_CannotEndOnTheSameTile() {
    // GIVEN
    Card card = TestCards.add(cardsDeck, 0, 1);
    Pawn pawn1 =
        TestPawns.place(gameState, new PawnId("0", 0), new PositionKey("0", 9));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("0", 1), new PositionKey("0", 10));

    // WHEN
    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    // THEN response message is correct
    assertEquals(CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertTrue(moveResponse.getMovePawn1().isEmpty()); // moves the pawn to the correct tile
    assertNull(moveResponse.getPawn1()); // moves the correct pawn
    // THEN Gamestate is correct
    assertEquals(new PositionKey("0", 9), gameState.getPawn(pawn1).getCurrentTileId());
    assertEquals(new PositionKey("0", 10), gameState.getPawn(pawn2).getCurrentTileId());
  }

  @Test
  void landingOnOwnPawn_NamesThatTileAsBlocked() {
    // GIVEN
    Card card = TestCards.add(cardsDeck, 0, 1);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("0", 0), new PositionKey("0", 9));
    TestPawns.place(gameState, new PawnId("0", 1), new PositionKey("0", 10));

    // WHEN
    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    // THEN the preview can mark the tile it would have landed on
    assertEquals(DESTINATION_OCCUPIED_BY_OWN_PAWN, moveResponse.getRejectionReason());
    assertEquals(new PositionKey("0", 10), moveResponse.getBlockedTile());
  }

  @Test
  void twoPawnsOnePlayer_CannotEndOnTheSameTile_DoesNotPlayCard() {
    // GIVEN
    Card card = TestCards.add(cardsDeck, 0, -1);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("0", 0), new PositionKey("0", 16));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("0", 1), new PositionKey("7", 15));
    int nrCardsBeforePlaying = cardsDeck.getCardsForPlayer("0").size();

    // WHEN
    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    // THEN response message is correct
    assertEquals(CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertEquals(nrCardsBeforePlaying, cardsDeck.getCardsForPlayer("0").size());
  }

  @Test
  void PawnOn15_PawnCannotBePlacedThere_Forwards() {
    // GIVEN
    Card card = TestCards.add(cardsDeck, 0, 1);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("0", 0), new PositionKey("0", 14));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("0", 1), new PositionKey("0", 15));

    // WHEN
    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    // THEN response message is correct
    assertEquals(CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertTrue(moveResponse.getMovePawn1().isEmpty()); // moves the pawn to the correct tile
    assertNull(moveResponse.getPawn1()); // moves the correct pawn
    // THEN Gamestate is correct
    assertEquals(new PositionKey("0", 14), gameState.getPawn(pawn1).getCurrentTileId());
    assertEquals(new PositionKey("0", 15), gameState.getPawn(pawn2).getCurrentTileId());
  }

  @Test
  void PawnOn15_PawnCannotBePlacedThere_Backwards() {
    // GIVEN
    Card card = TestCards.add(cardsDeck, 0, -1);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("0", 0), new PositionKey("1", 0));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("0", 1), new PositionKey("0", 15));

    // WHEN
    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    // THEN response message is correct
    assertEquals(CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertTrue(moveResponse.getMovePawn1().isEmpty());
    assertNull(moveResponse.getPawn1());
    // THEN Gamestate is correct
    assertEquals(new PositionKey("1", 0), gameState.getPawn(pawn1).getCurrentTileId());
    assertEquals(new PositionKey("0", 15), gameState.getPawn(pawn2).getCurrentTileId());
  }

  @Test
  void PawnOnOtherStart_PawnCannotBePlacedThere_Forwards() {
    // GIVEN
    Card card = TestCards.add(cardsDeck, 0, 1);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("0", 0), new PositionKey("0", 15));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("0", 1), new PositionKey("1", 0));

    // WHEN
    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    // THEN response message is correct
    assertEquals(CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertTrue(moveResponse.getMovePawn1().isEmpty());
    assertNull(moveResponse.getPawn1());
    // THEN Gamestate is correct
    assertEquals(new PositionKey("0", 15), gameState.getPawn(pawn1).getCurrentTileId());
    assertEquals(new PositionKey("1", 0), gameState.getPawn(pawn2).getCurrentTileId());
  }

  @Test
  void PawnOnOtherStart_PawnCannotBePlacedThere_Backwards() {
    // GIVEN
    Card card = TestCards.add(cardsDeck, 0, -1);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("0", 0), new PositionKey("1", 1));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("0", 1), new PositionKey("1", 0));

    // WHEN
    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    // THEN response message is correct
    assertEquals(CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertTrue(moveResponse.getMovePawn1().isEmpty()); // moves the pawn to the correct tile
    assertNull(moveResponse.getPawn1()); // moves the correct pawn
    // THEN Gamestate is correct
    assertEquals(new PositionKey("1", 1), gameState.getPawn(pawn1).getCurrentTileId());
    assertEquals(new PositionKey("1", 0), gameState.getPawn(pawn2).getCurrentTileId());
  }
}
