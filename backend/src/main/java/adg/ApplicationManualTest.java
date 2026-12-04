package adg;

import adg.keezen.GameRegistry;
import adg.keezen.GameSession;
import adg.keezen.GameState;
import com.adg.openapi.model.Player;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
// Not a SpringBootServletInitializer: Tomcat starts every initializer in the WAR, and only
// Application should run there.
public class ApplicationManualTest {

  public static void main(String[] args) {
    int NrPlayers = 3;

    SpringApplication.run(ApplicationManualTest.class, args);
    String sessionId = GameRegistry.createTestGame("123");
    GameSession session = GameRegistry.getGameOrThrow(sessionId);
    GameState gameState = session.getGameState();
    if (gameState.getPawns().isEmpty()) {
      for (int i = 0; i < NrPlayers; i++) {
        Player player = new Player("player" + i, String.valueOf(i));
        if (i == 0) {
          player.setIsPlaying(true);
        }
        gameState.addPlayer(player);
      }
    }
    // todo: remove testdata
    // todo: replace with isRunning method
    if (gameState.getPawns().isEmpty()) {
      gameState.start();
    }
  }
}
