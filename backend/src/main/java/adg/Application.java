package adg;

import adg.keezen.GameRegistry;
import adg.keezen.GameSession;
import adg.keezen.GameState;
import com.adg.openapi.model.Player;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

@SpringBootApplication(
    scanBasePackages = {
        "adg",
      "com.adg.openapi.api"
    }) // this is necessary to use generated REST classes
public class Application extends SpringBootServletInitializer {

  public static void main(String[] args) {
    int NrPlayers = 3;

    SpringApplication.run(Application.class, args);

    String sessionId = GameRegistry.createNewGame("123");
    GameSession session = GameRegistry.getGameOrThrow(sessionId);
    GameState gameState = session.getGameState();
    if (gameState.getPawns().isEmpty()) {
      for (int i = 0; i < NrPlayers; i++) {
        Player player = new Player().id("player" + i).name("player " + i);
        if (i == 0) {
          player.setIsPlaying(true);
        }
        System.out.println("application player:");
        System.out.println(player);
        gameState.addPlayer(player);
      }
    }
    System.out.println(gameState.getPlayers().size());
    // todo: remove testdata
    // todo: replace with isRunning method
    if (gameState.getPawns().isEmpty()) {
      gameState.start();
    }
  }

  @Override
  protected SpringApplicationBuilder configure(SpringApplicationBuilder builder) {
    return builder.sources(Application.class);
  }
}
