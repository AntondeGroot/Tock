package adg.keezen.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import adg.keezen.api.support.ApiUtil;
import adg.keezen.api.support.ApiCallsHelper;
import adg.keezen.api.support.BaseUnitTest;
import com.adg.openapi.model.Player;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.Test;

/** Bots taking their turns in a running game, as the people at the table see it. */
class BotTurnsApiTest extends BaseUnitTest {

  private final ApiCallsHelper api = new ApiCallsHelper();

  // Anna sits first, the two bots after her. When Anna forfeits, nobody has to ask the bots:
  // they play out the round between them, one after the other, until the next round is dealt and
  // it is a person's turn again — Anna's, with a fresh hand. And there they stop: the turn stays
  // with her until she plays.
  @Test
  void afterAPersonsTurn_theBotsPlayTheirTurns_untilAPersonIsOnTurnAgain()
      throws InterruptedException {
    String sessionId = api.createNewGameWithOptions(
        "bot-turns-" + UUID.randomUUID().toString().substring(0, 8), 3, Map.of("botCount", 2));
    api.addPlayerToGame(sessionId, new Player("anna", "Anna"));
    ApiUtil.startGameForTesting(sessionId);
    assertEquals("anna", ApiUtil.getPlayerIdTurn(sessionId));

    api.playerForfeits(sessionId, "anna");

    waitUntil(() -> "anna".equals(ApiUtil.getPlayerIdTurn(sessionId))
        && !api.getPlayerCards(sessionId, "anna").isEmpty());
    Thread.sleep(300);
    assertEquals("anna", ApiUtil.getPlayerIdTurn(sessionId));
    assertFalse(api.getPlayerCards(sessionId, "anna").isEmpty());
  }

  // Leaving can hand the turn to a bot, and the bot takes it then too. Anna forfeits, so it is
  // Bram's turn; Bram leaves, and the bot after him plays on — the round to its end, the next one
  // dealt — until it is Anna's turn again. And a table with only bots left has no one to play for:
  // when Anna leaves too, the game is gone, rather than the bot playing on to an empty room.
  @Test
  void aBotTakesTheTurnALeaverHandsIt_andTheGameEndsWhenTheLastPersonLeaves()
      throws InterruptedException {
    String sessionId = api.createNewGameWithOptions(
        "leaving-" + UUID.randomUUID().toString().substring(0, 8), 3, Map.of("botCount", 1));
    api.addPlayerToGame(sessionId, new Player("anna", "Anna"));
    api.addPlayerToGame(sessionId, new Player("bram", "Bram"));
    ApiUtil.startGameForTesting(sessionId);
    api.playerForfeits(sessionId, "anna");
    assertEquals("bram", ApiUtil.getPlayerIdTurn(sessionId));

    api.leaveGame(sessionId, "bram");

    waitUntil(() -> "anna".equals(ApiUtil.getPlayerIdTurn(sessionId))
        && !api.getPlayerCards(sessionId, "anna").isEmpty());

    assertTrue(gameIsListed(sessionId), "still there with Anna at the table");

    api.leaveGame(sessionId, "anna");

    assertFalse(gameIsListed(sessionId), "gone once only the bot is left");
  }

  private boolean gameIsListed(String sessionId) {
    return api.getAllGames().stream().anyMatch(game -> sessionId.equals(game.get("id")));
  }

  /** Wait — up to ten seconds — until {@code condition} holds; fail if it never does. */
  private static void waitUntil(BooleanSupplier condition) throws InterruptedException {
    long deadline = System.currentTimeMillis() + 10_000;
    while (!condition.getAsBoolean()) {
      assertTrue(System.currentTimeMillis() < deadline, "the condition never came true");
      Thread.sleep(50);
    }
  }
}
