package adg.keezen.moves;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.keezen.TestGames;
import adg.keezen.TestPawns;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.PositionKey;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Whether a pawn may pass player 0's start tile, on its way from player 2's section. */
class StartTileLogicTest {

  private static final PositionKey PLAYER_0_START = new PositionKey("0", 0);

  private GameState gameState;
  private Pawn mover;

  @BeforeEach
  void setup() {
    gameState = new GameSession().getGameState();
    TestGames.withPlayers(gameState, 3);
    mover = TestPawns.place(gameState, new PawnId("2", 1), new PositionKey("2", 12));
  }

  @AfterEach
  void tearDown() {
    gameState.tearDown();
  }

  @Test
  void aStartTile_canBePassed_whenItIsEmpty() {
    assertTrue(gameState.board().canPassStartTile(mover, PLAYER_0_START));
  }

  @Test
  void aStartTile_canBePassed_whenAnotherOfTheMoversOwnPawnsStandsOnIt() {
    TestPawns.place(gameState, new PawnId("2", 2), PLAYER_0_START);

    assertTrue(gameState.board().canPassStartTile(mover, PLAYER_0_START));
  }

  @Test
  void aStartTile_canBePassed_whenAThirdPlayersPawnStandsOnIt() {
    TestPawns.place(gameState, new PawnId("1", 2), PLAYER_0_START);

    assertTrue(gameState.board().canPassStartTile(mover, PLAYER_0_START));
  }

  @Test
  void aStartTile_cannotBePassed_whenItsOwnersPawnStandsOnIt() {
    TestPawns.place(gameState, new PawnId("0", 1), PLAYER_0_START);

    assertFalse(gameState.board().canPassStartTile(mover, PLAYER_0_START));
  }
}
