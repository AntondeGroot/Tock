package adg.keezen.UnitTests;

import static org.junit.jupiter.api.Assertions.assertEquals;

import adg.keezen.GameSession;
import adg.keezen.GameState;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.Player;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

public class GameStateTest {

  private static final int PAWNS_PER_PLAYER = 4;

  private GameState gameState;

  @BeforeEach
  void setUp() {
    GameSession engine = new GameSession("GameStateTest");
    gameState = engine.getGameState();

    gameState.stop();
    gameState.tearDown();
  }

  @AfterEach
  void tearDown() {
    gameState.tearDown();
  }

  @ParameterizedTest
  @ValueSource(ints = {2, 8})
  void everyPlayer_startsWithFourPawns_allDistinct(int nrPlayers) {
    for (int i = 0; i < nrPlayers; i++) {
      gameState.addPlayer(new Player(String.valueOf(i), String.valueOf(i)));
    }
    gameState.start();

    List<Pawn> pawns = gameState.getPawns();
    assertEquals(nrPlayers * PAWNS_PER_PLAYER, pawns.size());
    assertEquals(nrPlayers * PAWNS_PER_PLAYER, new HashSet<>(pawns).size());
  }
}
