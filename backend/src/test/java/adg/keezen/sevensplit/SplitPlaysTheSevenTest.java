package adg.keezen.sevensplit;

import static com.adg.openapi.model.MoveResult.CANNOT_MAKE_MOVE;
import static com.adg.openapi.model.MoveResult.CAN_MAKE_MOVE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import adg.keezen.CardsDeckInterface;
import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.keezen.TestCards;
import adg.keezen.TestGames;
import adg.keezen.TestMoves;
import adg.keezen.TestPawns;
import adg.processing.ProcessOnSplit;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveResponse;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.PositionKey;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** What splitting a Seven does with the card, the hand and the turn — not where the pawns go. */
class SplitPlaysTheSevenTest {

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
  }

  @Test
  void aSplit_takesTheSevenOutOfTheHand_andOnlyThatOneCard() {
    Card seven = TestCards.replaceFirstWithSeven(cardsDeck, 0);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("0", 0), new PositionKey("0", 3));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("0", 1), new PositionKey("0", 8));
    int handBefore = cardsDeck.getCardsForPlayer("0").size();

    MoveResponse response = new MoveResponse();
    ProcessOnSplit.process(gameState, TestMoves.split(pawn1, 3, pawn2, 4, seven), response);

    assertEquals(CAN_MAKE_MOVE, response.getResult());
    assertFalse(cardsDeck.playerHasCard("0", seven));
    assertEquals(handBefore - 1, cardsDeck.getCardsForPlayer("0").size());
  }

  /** One Seven, played once: it lands on the pile once, though two pawns moved with it. */
  @Test
  void aSplit_putsTheSevenOnThePileOnce() {
    Card seven = TestCards.replaceFirstWithSeven(cardsDeck, 0);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("0", 0), new PositionKey("0", 3));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("0", 1), new PositionKey("0", 8));

    MoveResponse response = new MoveResponse();
    ProcessOnSplit.process(gameState, TestMoves.split(pawn1, 3, pawn2, 4, seven), response);

    assertEquals(CAN_MAKE_MOVE, response.getResult());
    long sevensOnThePile = cardsDeck.getPlayedCards().stream()
        .filter(card -> card.getUuid().equals(seven.getUuid()))
        .count();
    assertEquals(1, sevensOnThePile);
  }

  /** Two pawns move, but it is one turn: with three players, a second step would skip player 1. */
  @Test
  void aSplit_passesTheTurnOnce_toTheNextPlayer() {
    Card seven = TestCards.replaceFirstWithSeven(cardsDeck, 0);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("0", 0), new PositionKey("0", 3));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("0", 1), new PositionKey("0", 8));
    assertEquals("0", gameState.getPlayerIdTurn());

    MoveResponse response = new MoveResponse();
    ProcessOnSplit.process(gameState, TestMoves.split(pawn1, 3, pawn2, 4, seven), response);

    assertEquals(CAN_MAKE_MOVE, response.getResult());
    assertEquals("1", gameState.getPlayerIdTurn());
  }

  /** Like any last card: once the Seven is played, the hand is empty and their round is over. */
  @Test
  void aSplitWithTheLastCard_putsThePlayerOutForTheRound() {
    Card seven = TestCards.replaceFirstWithSeven(cardsDeck, 0);
    cardsDeck.setHandForTesting("0", List.of(seven));
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("0", 0), new PositionKey("0", 3));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("0", 1), new PositionKey("0", 8));

    MoveResponse response = new MoveResponse();
    ProcessOnSplit.process(gameState, TestMoves.split(pawn1, 3, pawn2, 4, seven), response);

    assertEquals(CAN_MAKE_MOVE, response.getResult());
    assertTrue(cardsDeck.getCardsForPlayer("0").isEmpty());
    assertFalse(gameState.getActivePlayers().contains("0"));
    assertEquals("1", gameState.getPlayerIdTurn());
  }

  /** The first half alone may be fine: a split is made whole or not at all. */
  @Test
  void aSplitWhoseSecondHalfIsRefused_movesNoPawn_andKeepsTheSevenAndTheTurn() {
    Card seven = TestCards.replaceFirstWithSeven(cardsDeck, 0);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("0", 0), new PositionKey("0", 3));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("0", 1), new PositionKey("0", 8));
    TestPawns.place(gameState, new PawnId("0", 2), new PositionKey("0", 12)); // where pawn2 lands

    MoveResponse response = new MoveResponse();
    ProcessOnSplit.process(gameState, TestMoves.split(pawn1, 3, pawn2, 4, seven), response);

    assertEquals(CANNOT_MAKE_MOVE, response.getResult());
    assertEquals(new PositionKey("0", 3), gameState.getPawn(pawn1).getCurrentTileId());
    assertEquals(new PositionKey("0", 8), gameState.getPawn(pawn2).getCurrentTileId());
    assertTrue(cardsDeck.playerHasCard("0", seven));
    assertEquals("0", gameState.getPlayerIdTurn());
  }
}
