package adg.keezen;

import com.adg.openapi.model.Player;

/** Games set up for a test. */
public final class TestGames {

  private TestGames() {}

  /**
   * Start {@code gameState} afresh with {@code nrPlayers} players, with ids and names "0", "1", …
   * seated in that order (not shuffled).
   */
  public static void withPlayers(GameState gameState, int nrPlayers) {
    gameState.stop();
    for (int i = 0; i < nrPlayers; i++) {
      gameState.addPlayer(new Player(String.valueOf(i), String.valueOf(i)));
    }
    gameState.start(false);
  }
}
