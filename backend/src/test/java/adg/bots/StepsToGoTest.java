package adg.bots;

import static adg.keezen.UnitTests.GameStateUtil.createGame_With_NPlayers;
import static adg.keezen.UnitTests.GameStateUtil.givePlayerCard;
import static adg.keezen.UnitTests.GameStateUtil.placePawnOnBoard;
import static com.adg.openapi.model.TempMessageType.MAKE_MOVE;
import static org.junit.jupiter.api.Assertions.assertEquals;

import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.processing.MoveDispatch;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveRequest;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.PositionKey;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@link StepsToGo}: how far a pawn still has to go to its finish lane, which a computer player
 * measures progress by. Four seats, so a round of the board is 4 sections of 16 tiles: 64 steps.
 */
class StepsToGoTest {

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

  // A pawn of player 0 on its start tile has the whole round ahead of it, and every step along
  // the track takes one off — also past the end of its own section into player 1's. A pawn still
  // in the nest has one step more: it has to come out first.
  @Test
  void aPawnOnItsStartTile_hasAFullRoundToGo_andEachStepTakesOneOff() {
    StepsToGo stepsToGo = new StepsToGo(gameState);

    assertEquals(64, stepsToGo.of("0", new PositionKey("0", 0)));
    assertEquals(59, stepsToGo.of("0", new PositionKey("0", 5)));
    assertEquals(48, stepsToGo.of("0", new PositionKey("1", 0)));
    assertEquals(65, stepsToGo.of("0", new PositionKey("0", -1)));
  }

  // A pawn just brought out and played a 4 straight away steps back out of its own section into
  // the one before it, which leads into its finish lane: it ends 4 short of the lane, the best
  // start a pawn can have. The 4 is played for real, so this follows the board's actual route.
  // From there the count runs on into the lane and below zero: deeper in, less to go.
  @Test
  void fourBackFromTheStartTile_leavesFourToGo_andTheFinishLaneCountsOnBelowZero() {
    StepsToGo stepsToGo = new StepsToGo(gameState);
    Card four = givePlayerCard(engine.getCardsDeck(), 0, 4);
    Pawn pawn = placePawnOnBoard(gameState, new PawnId("0", 0), new PositionKey("0", 0));
    MoveRequest backFour = new MoveRequest();
    backFour.setPlayerId("0");
    backFour.setCardId(four.getUuid());
    backFour.setPawn1Id(pawn.getPawnId());
    backFour.setStepsPawn1(-4);
    backFour.setTempMessageType(MAKE_MOVE);

    MoveDispatch.dispatch(gameState, "0", backFour);

    assertEquals(4, stepsToGo.of(gameState.getPawn(pawn.getPawnId())));
    assertEquals(0, stepsToGo.of("0", new PositionKey("0", 16)));
    assertEquals(-3, stepsToGo.of("0", new PositionKey("0", 19)));
  }
}
