package adg.keezen.turns;

import static org.junit.jupiter.api.Assertions.assertEquals;

import adg.keezen.CardsDeckInterface;
import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.keezen.TestGames;
import adg.keezen.TestTurns;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Who starts the next round, on the real deck: three players "0", "1", "2" seated in that order,
 * dealt 5 cards in the first round, then 4, 4, and 5 again.
 */
class RoundStarterTest {

  private GameState gameState;
  private CardsDeckInterface cardsDeck;

  @BeforeEach
  void setUp() {
    GameSession engine = new GameSession();
    gameState = engine.getGameState();
    cardsDeck = engine.getCardsDeck();

    TestGames.withPlayers(gameState, 3);
  }

  /**
   * Each round starts one seat further than the one before, whoever ended it. A step is "0 plays"
   * (one card), "0 plays out" (the rest of their hand) or "0 forfeits"; ";" marks a new round.
   */
  @ParameterizedTest(name = "{0} → {1} starts")
  @CsvSource(
      delimiter = '|',
      textBlock =
          """
          0 plays, 1 forfeits, 2 forfeits, 0 plays out                                     | 1
          0 plays, 1 plays, 2 forfeits, 0 forfeits, 1 plays out                            | 1
          0 forfeits, 1 plays, 2 forfeits, 1 plays out                                     | 1
          0 forfeits, 1 forfeits, 2 plays out                                              | 1
          0 forfeits, 1 forfeits, 2 forfeits                                               | 1
          0 forfeits, 1 forfeits, 2 forfeits; 1 forfeits, 2 forfeits, 0 plays out          | 2
          0 forfeits, 1 forfeits, 2 forfeits; 1 plays, 2 forfeits, 0 forfeits, 1 plays out | 2
          0 forfeits, 1 forfeits, 2 forfeits; 1 forfeits, 2 plays, 0 forfeits, 2 plays out | 2
          0 forfeits, 1 forfeits, 2 forfeits; 1 forfeits, 2 forfeits, 0 forfeits           | 2
          0 forfeits, 1 forfeits, 2 forfeits; 1 forfeits, 2 forfeits, 0 forfeits; \
            2 forfeits, 0 plays, 1 forfeits, 0 plays out                                   | 0
          0 forfeits, 1 forfeits, 2 forfeits; 1 forfeits, 2 forfeits, 0 forfeits; \
            2 forfeits, 0 forfeits, 1 plays out                                            | 0
          0 forfeits, 1 forfeits, 2 forfeits; 1 forfeits, 2 forfeits, 0 forfeits; \
            2 plays, 0 forfeits, 1 forfeits, 2 plays out                                   | 0
          0 forfeits, 1 forfeits, 2 forfeits; 1 forfeits, 2 forfeits, 0 forfeits; \
            2 forfeits, 0 forfeits, 1 forfeits                                             | 0
          """)
  void eachRound_startsOneSeatFurther(String steps, String startsTheNextRound) {
    // WHEN
    play(steps);

    // THEN
    assertEquals(startsTheNextRound, gameState.getPlayerIdTurn());
  }

  // ── Helpers ───────────────────────────────────────────────────────────────

  /** Play the steps of {@link #eachRound_startsOneSeatFurther}, in order. */
  private void play(String steps) {
    for (String step : steps.split("[,;]")) {
      String[] playerAndAction = step.trim().split(" ", 2);
      String player = playerAndAction[0];
      switch (playerAndAction[1]) {
        case "plays" -> TestTurns.playATurn(gameState, cardsDeck, player);
        case "plays out" -> TestTurns.playRemainingCards(gameState, cardsDeck, player);
        case "forfeits" -> gameState.processOnForfeit(player);
        default -> throw new IllegalArgumentException("Unknown step: " + step);
      }
    }
  }
}
