package adg.keezen.moves;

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
import adg.processing.ProcessOnSplit;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveRequest;
import com.adg.openapi.model.MoveResponse;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.PositionKey;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MovingAndKillTest {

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
  }

  /**
   * The pawn lands exactly where an opponent's pawn stands: that pawn goes back to its nest, and
   * the response shows both walks. The victim is the first pawn of player {@code victimOwner}.
   */
  @ParameterizedTest(name = "{0}")
  @CsvSource({
    "on an ordinary tile going forward,                    1, 0,  9, 1, 0, 10",
    "on an ordinary tile going backward,                  -1, 0, 11, 1, 0, 10",
    "on another player's start tile going forward,         1, 0, 15, 2, 1,  0",
    "on another player's start tile going backward,       -1, 1,  1, 2, 1,  0",
    "in the next section going forward,                   12, 0,  9, 2, 1,  5",
    "in the previous section going backward,             -12, 1,  5, 2, 0,  9",
  })
  void aPawnLandingOnAnOpponent_sendsItHome(String where, int steps, String fromSection,
      int fromTile, String victimOwner, String landingSection, int landingTile) {
    PositionKey landing = new PositionKey(landingSection, landingTile);
    Card card = TestCards.add(cardsDeck, 0, steps);
    Pawn mover = TestPawns.firstPawnOn(gameState, "0", new PositionKey(fromSection, fromTile));
    Pawn victim = TestPawns.firstPawnOn(gameState, victimOwner, landing);

    ProcessOnMove.process(gameState, TestMoves.move(mover, card), moveResponse);

    assertEquals(landing, moveResponse.getMovePawn1().getLast());
    assertEquals(List.of(landing, victim.getNestTileId()), moveResponse.getMovePawnKilledByPawn1());
    assertEquals(landing, gameState.getPawn(mover).getCurrentTileId());
    assertEquals(victim.getNestTileId(), gameState.getPawn(victim).getCurrentTileId());
  }

  @Test
  void theFirstPawnOfASplit_sendsAnOpponentHome_asItsKill() {
    // GIVEN
    Card card = TestCards.replaceFirstWithSeven(cardsDeck, 0);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("0", 1), new PositionKey("0", 0));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("0", 2), new PositionKey("0", 14));
    Pawn otherPawn1 = TestPawns.place(gameState, new PawnId("1", 1), new PositionKey("0", 3));

    // WHEN
    MoveRequest moveMessage = TestMoves.split(pawn1, 3, pawn2, 4, card);
    ProcessOnSplit.process(gameState, moveMessage, moveResponse);

    // THEN
    assertEquals(otherPawn1.getNestTileId(), gameState.getPawn(otherPawn1).getCurrentTileId());
    assertEquals(otherPawn1.getPawnId(), moveResponse.getPawnKilledByPawn1().getPawnId());
    assertNull(moveResponse.getPawnKilledByPawn2());
  }

  @Test
  void theSecondPawnOfASplit_sendsAnOpponentHome_asItsKill() {
    // GIVEN
    Card card = TestCards.replaceFirstWithSeven(cardsDeck, 0);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("0", 1), new PositionKey("0", 0));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("0", 2), new PositionKey("0", 6));
    Pawn otherPawn1 = TestPawns.place(gameState, new PawnId("1", 1), new PositionKey("0", 8));

    // WHEN
    MoveRequest moveMessage = TestMoves.split(pawn1, 5, pawn2, 2, card);
    ProcessOnSplit.process(gameState, moveMessage, moveResponse);

    // THEN
    assertEquals(otherPawn1.getNestTileId(), gameState.getPawn(otherPawn1).getCurrentTileId());
    assertEquals(otherPawn1.getPawnId(), moveResponse.getPawnKilledByPawn2().getPawnId());
    assertNull(moveResponse.getPawnKilledByPawn1());
  }
}
