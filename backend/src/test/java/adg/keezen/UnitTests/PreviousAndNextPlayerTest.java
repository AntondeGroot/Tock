package adg.keezen.UnitTests;

import static org.junit.jupiter.api.Assertions.assertEquals;

import adg.keezen.GameSession;
import adg.keezen.GameState;
import com.adg.openapi.model.Player;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class PreviousAndNextPlayerTest {

  private GameState gameState;

  @BeforeEach
  void setUp() {
    gameState = new GameSession().getGameState();
  }

  @Test
  void thePreviousPlayer_followsTheSeating_notTheOrderOfTheIds() {
    String player1 = UUID.randomUUID().toString();
    String player2 = UUID.randomUUID().toString();
    String player3 = UUID.randomUUID().toString();

    gameState.stop();
    gameState.addPlayer(new Player(player1, "player 1"));
    gameState.addPlayer(new Player(player2, "player 2"));
    gameState.addPlayer(new Player(player3, "player 3"));
    gameState.start(false);

    assertEquals(player3, gameState.previousPlayerId(player1));
    assertEquals(player2, gameState.previousPlayerId(player3));
    assertEquals(player1, gameState.previousPlayerId(player2));
  }
}
