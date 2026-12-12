package adg.keezen.moves;

import static com.adg.openapi.model.MoveRejectionReason.DESTINATION_OCCUPIED_BY_OWN_PAWN;
import static com.adg.openapi.model.MoveResult.CANNOT_MAKE_MOVE;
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

  /** Nothing moves, and the response shows no walk: a player's own pawns never share a tile. */
  @ParameterizedTest(name = "{0}")
  @CsvSource({
    "on an ordinary tile,                              1, 0,  9, 0, 10",
    "on the last tile of a section,                    1, 0, 14, 0, 15",
    "on the last tile of a section going backward,    -1, 1,  0, 0, 15",
    "on another player's start tile,                   1, 0, 15, 1,  0",
    "on another player's start tile going backward,   -1, 1,  1, 1,  0",
  })
  void aPawnCannotLand_onAnotherOfItsOwnPawns(String where, int steps, String fromSection,
      int fromTile, String ownPawnSection, int ownPawnTile) {
    PositionKey from = new PositionKey(fromSection, fromTile);
    PositionKey ownPawnsTile = new PositionKey(ownPawnSection, ownPawnTile);
    Card card = TestCards.add(cardsDeck, 0, steps);
    Pawn mover = TestPawns.place(gameState, new PawnId("0", 0), from);
    Pawn ownPawn = TestPawns.place(gameState, new PawnId("0", 1), ownPawnsTile);

    ProcessOnMove.process(gameState, TestMoves.move(mover, card), moveResponse);

    assertEquals(CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertTrue(moveResponse.getMovePawn1().isEmpty());
    assertNull(moveResponse.getPawn1());
    assertEquals(from, gameState.getPawn(mover).getCurrentTileId());
    assertEquals(ownPawnsTile, gameState.getPawn(ownPawn).getCurrentTileId());
  }

  @Test
  void aMoveRefusedForAnOwnPawn_namesThatTileAsBlocked() {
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
  void aMoveRefusedForAnOwnPawn_keepsTheCardInTheHand() {
    // GIVEN
    Card card = TestCards.add(cardsDeck, 0, -1);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("0", 0), new PositionKey("0", 16));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("0", 1), new PositionKey("7", 15));
    int nrCardsBeforePlaying = cardsDeck.getCardsForPlayer("0").size();

    // WHEN
    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    // THEN
    assertEquals(CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertEquals(nrCardsBeforePlaying, cardsDeck.getCardsForPlayer("0").size());
  }
}
