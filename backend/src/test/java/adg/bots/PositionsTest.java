package adg.bots;

import static adg.keezen.UnitTests.GameStateUtil.createGame_With_NPlayers;
import static adg.keezen.UnitTests.GameStateUtil.givePlayerCard;
import static adg.keezen.UnitTests.GameStateUtil.placePawnOnBoard;
import static com.adg.openapi.model.TempMessageType.CHECK_MOVE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.processing.LegalMoves;
import adg.processing.LegalMoves.LegalMove;
import adg.processing.MoveDispatch;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveResponse;
import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.PositionKey;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@link Positions}: where the pawns stand, and where a move would leave them. Four seats. */
class PositionsTest {

  private GameSession engine;
  private GameState gameState;

  @BeforeEach
  void setUp() {
    engine = new GameSession();
    gameState = engine.getGameState();
    createGame_With_NPlayers(gameState, 4);
  }

  @AfterEach
  void tearDown() {
    gameState.tearDown();
    engine.getCardsDeck().reset();
  }

  // To weigh a move, the bot needs where it would leave the pawns without making it. Checking the
  // move tells: player 0's 5 takes its pawn from tile 3 onto tile 8, where player 1's pawn
  // stands, and sends that one back to its nest. The real game is left as it was.
  @Test
  void aCheckedMove_showsWhereItWouldLeaveThePawns_withoutMakingIt() {
    Card five = givePlayerCard(engine.getCardsDeck(), 0, 5);
    PawnId mine = new PawnId("0", 0);
    PawnId theirs = new PawnId("1", 0);
    placePawnOnBoard(gameState, mine, new PositionKey("0", 3));
    placePawnOnBoard(gameState, theirs, new PositionKey("0", 8));
    Positions now = Positions.of(gameState);
    LegalMove fiveSteps = LegalMoves.of(gameState, "0", List.of(five)).getFirst();

    MoveResponse checked =
        MoveDispatch.dispatch(gameState, "0", fiveSteps.toRequest("0", CHECK_MOVE));
    Positions after = now.after(checked);

    assertEquals(new PositionKey("0", 8), after.tiles().get(mine));
    assertEquals("1", after.tiles().get(theirs).getPlayerId());
    assertTrue(after.tiles().get(theirs).getTileNr() < 0, "back in its nest");
    assertEquals(now, Positions.of(gameState), "the game itself is unchanged");
  }
}
