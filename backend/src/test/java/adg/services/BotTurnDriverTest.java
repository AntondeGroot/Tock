package adg.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import adg.keezen.GameRegistry;
import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.keezen.KeezenGameOptions;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.Player;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@link BotTurnDriver}: plays the bots' turns. Anna and one bot, seated in that order; the driver
 * waits no time between moves here, and the pushes to the players go nowhere.
 */
class BotTurnDriverTest {

  private String sessionId;
  private GameSession session;
  private GameState gameState;
  private String bot;
  private final BotTurnDriver driver = new BotTurnDriver(mock(SseEmitterService.class), 0);

  @BeforeEach
  void setUp() {
    sessionId = GameRegistry.createNewGame("bots-" + UUID.randomUUID(), "bots", 2);
    session = GameRegistry.getGame(sessionId);
    gameState = session.getGameState();
    KeezenGameOptions.apply(gameState, Map.of("botCount", 1));
    gameState.addPlayer(new Player("anna", "Anna"));
    gameState.seatBots(List.of(), 2);
    gameState.start(false);
    bot = gameState.getPlayers().stream()
        .map(Player::getId)
        .filter(gameState::isBot)
        .findFirst()
        .orElseThrow();
  }

  @AfterEach
  void tearDown() {
    GameRegistry.removeGame(sessionId);
  }

  // When it is a bot's turn, nobody has to ask: the driver has the bot make its move. Holding a
  // King, with its pawns in the nest, the bot brings one out — and the turn passes on to Anna.
  @Test
  void onABotsTurn_theBotMakesItsMove_andTheTurnPassesOn() throws InterruptedException {
    gameState.setPlayerIdTurn(bot);
    session.getCardsDeck().setHandForTesting(bot, List.of(new Card().suit(0).value(13).uuid(1)));

    driver.ensureDriving(sessionId);

    waitUntil(() -> "anna".equals(gameState.getPlayerIdTurn()));
    List<Pawn> outOfTheNest = gameState.getPawns().stream()
        .filter(p -> p.getPlayerId().equals(bot) && p.getCurrentTileId().getTileNr() >= 0)
        .toList();
    assertEquals(1, outOfTheNest.size());
  }

  /** Wait — up to two seconds — until {@code condition} holds; fail if it never does. */
  private static void waitUntil(java.util.function.BooleanSupplier condition)
      throws InterruptedException {
    long deadline = System.currentTimeMillis() + 2000;
    while (!condition.getAsBoolean()) {
      assertTrue(System.currentTimeMillis() < deadline, "the condition never came true");
      Thread.sleep(10);
    }
  }
}
