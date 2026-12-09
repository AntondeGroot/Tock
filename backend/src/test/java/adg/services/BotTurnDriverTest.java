package adg.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import adg.keezen.GameRegistry;
import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.keezen.KeezenGameOptions;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveResult;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.Player;
import com.adg.openapi.model.PositionKey;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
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
  private final SseEmitterService pushes = mock(SseEmitterService.class);
  private final BotTurnDriver driver = new BotTurnDriver(pushes, 0);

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

  // A bot's move is a move like anyone's: the card it played leaves its hand — the King here, so
  // its 5 is left — the new state goes out to every player at the table, and the move is kept as
  // the last one made, which the players' screens play back as the pawn walking.
  @Test
  void aBotsMove_takesTheCardFromItsHand_goesOutToEveryone_andIsTheLastMoveMade()
      throws InterruptedException {
    gameState.setPlayerIdTurn(bot);
    Card king = new Card().suit(0).value(13).uuid(1);
    Card five = new Card().suit(0).value(5).uuid(2);
    session.getCardsDeck().setHandForTesting(bot, List.of(king, five));

    driver.ensureDriving(sessionId);

    waitUntil(() -> "anna".equals(gameState.getPlayerIdTurn()));
    assertEquals(List.of(five), session.getCardsDeck().getCardsForPlayer(bot));
    verify(pushes, timeout(2000)).push(eq(sessionId), same(session));
    assertEquals(MoveResult.CAN_MAKE_MOVE, session.getLastMoveResponse().getResult());
  }

  // A bot forfeits as a person does, under the same rules. With every pawn in its nest and only a
  // 5, it cannot move: its hand is thrown in and the turn passes to Anna. Under "must play if
  // possible" it may not forfeit while it has a move, however bad: its only card, a 4, walks its
  // pawn from 3 short of its finish lane back to 7 short — and it plays that, rather than try a
  // forfeit the game would refuse.
  @Test
  void aBotForfeitsWhenItCannotMove_butUnderMustPlayItMakesEvenABadMove()
      throws InterruptedException {
    gameState.setPlayerIdTurn(bot);
    session.getCardsDeck().setHandForTesting(bot, List.of(new Card().suit(0).value(5).uuid(1)));

    driver.ensureDriving(sessionId);

    waitUntil(() -> "anna".equals(gameState.getPlayerIdTurn()));
    assertTrue(session.getCardsDeck().getCardsForPlayer(bot).isEmpty(), "its hand thrown in");

    gameState.setMustPlayIfPossible(true);
    PawnId pawn = new PawnId(bot, 0);
    gameState.movePawn(new Pawn(bot, pawn, new PositionKey("anna", 13), new PositionKey(bot, -1)));
    gameState.setPlayerIdTurn(bot);
    session.getCardsDeck().setHandForTesting(bot, List.of(new Card().suit(0).value(4).uuid(2)));

    driver.ensureDriving(sessionId);

    waitUntil(() -> "anna".equals(gameState.getPlayerIdTurn()));
    assertEquals(new PositionKey("anna", 9), gameState.getPawn(pawn).getCurrentTileId());
  }

  // A bot waits a moment before each move, so the people at the table can see what happens.
  // While it waits it holds nothing: a person's request — which needs the game's lock, as the
  // bot's move does — goes straight through, rather than waiting for the bot to make up its mind.
  @Test
  void aBotPausesBeforeItsMove_andAPersonsRequestIsNotHeldUpMeanwhile()
      throws InterruptedException {
    BotTurnDriver unhurried = new BotTurnDriver(pushes, 500);
    gameState.setPlayerIdTurn(bot);
    session.getCardsDeck().setHandForTesting(bot, List.of(new Card().suit(0).value(13).uuid(1)));

    unhurried.ensureDriving(sessionId);
    Thread.sleep(100);

    assertEquals(bot, gameState.getPlayerIdTurn(), "still thinking");
    long asked = System.nanoTime();
    synchronized (session) {
      long heldUpMs = (System.nanoTime() - asked) / 1_000_000;
      assertTrue(heldUpMs < 100, "a request waited " + heldUpMs + " ms for the bot");
    }
    waitUntil(() -> "anna".equals(gameState.getPlayerIdTurn()));
  }

  // A game has one driver at a time, however many requests ask for one at once. Anna sits with
  // two bots, both due to play, and five triggers come in together. The bots each move once, one
  // after the other — the second a full pause after the first, as with a single driver, not on
  // its heels because a second driver happened to be waiting too.
  @Test
  void triggersComingInTogether_runOneDriver_soEachBotStillPausesBeforeItsMove()
      throws InterruptedException {
    String table = GameRegistry.createNewGame("bots-" + UUID.randomUUID(), "bots", 3);
    GameSession game = GameRegistry.getGame(table);
    try {
      KeezenGameOptions.apply(game.getGameState(), Map.of("botCount", 2));
      game.getGameState().addPlayer(new Player("anna", "Anna"));
      game.getGameState().seatBots(List.of(), 3);
      game.getGameState().start(false);
      game.getGameState().setPlayerIdTurn("bot-1");
      for (String id : List.of("bot-1", "bot-2")) {
        game.getCardsDeck().setHandForTesting(id, List.of(new Card().suit(0).value(13).uuid(1)));
      }
      List<Long> pushedAt = Collections.synchronizedList(new ArrayList<>());
      SseEmitterService timed = mock(SseEmitterService.class);
      doAnswer(call -> pushedAt.add(System.nanoTime()))
          .when(timed).push(eq(table), same(game));
      BotTurnDriver unhurried = new BotTurnDriver(timed, 300);

      List<Thread> triggers = new ArrayList<>();
      for (int i = 0; i < 5; i++) triggers.add(new Thread(() -> unhurried.ensureDriving(table)));
      triggers.forEach(Thread::start);

      waitUntil(() -> "anna".equals(game.getGameState().getPlayerIdTurn()));
      Thread.sleep(400); // room for any second driver to make a move it should not
      assertEquals(2, pushedAt.size(), "one move per bot");
      long gapMs = (pushedAt.get(1) - pushedAt.get(0)) / 1_000_000;
      assertTrue(gapMs >= 250, "the second bot moved " + gapMs + " ms after the first");
    } finally {
      GameRegistry.removeGame(table);
    }
  }

  // A game that is gone stops its bots. Here the room closes the game while the bot is still
  // thinking: the bot makes no move once it is done thinking, and nothing goes out to anyone.
  @Test
  void aGameThatIsGone_stopsItsBots_evenMidThought() throws InterruptedException {
    BotTurnDriver unhurried = new BotTurnDriver(pushes, 300);
    gameState.setPlayerIdTurn(bot);
    session.getCardsDeck().setHandForTesting(bot, List.of(new Card().suit(0).value(13).uuid(1)));

    unhurried.ensureDriving(sessionId);
    Thread.sleep(100);
    GameRegistry.removeGame(sessionId);
    Thread.sleep(500);

    assertEquals(List.of(new Card().suit(0).value(13).uuid(1)),
        session.getCardsDeck().getCardsForPlayer(bot), "its King still in hand");
    verify(pushes, never()).push(eq(sessionId), same(session));
  }

  /** Wait — up to two seconds — until {@code condition} holds; fail if it never does. */
  private static void waitUntil(BooleanSupplier condition)
      throws InterruptedException {
    long deadline = System.currentTimeMillis() + 2000;
    while (!condition.getAsBoolean()) {
      assertTrue(System.currentTimeMillis() < deadline, "the condition never came true");
      Thread.sleep(10);
    }
  }
}
