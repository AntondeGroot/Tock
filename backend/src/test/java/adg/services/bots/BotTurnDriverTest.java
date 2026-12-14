package adg.services.bots;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import adg.bots.BotWeights;
import adg.bots.PlayWeights;
import adg.bots.TrainedWeights;
import adg.keezen.GameRegistry;
import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.keezen.KeezenGameOptions;
import adg.services.sse.SseEmitterService;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveResult;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.Player;
import com.adg.openapi.model.PositionKey;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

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
    gameState.seatBots(List.of());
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
      game.getGameState().seatBots(List.of());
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

  // A bot answers its teammate's ask at once: not when its turn comes, and not once the asker has
  // picked the card they give in return. Anna, on turn, asks her bot teammate for a King or Ace
  // and has not picked yet; the bot, holding a King, an Ace and a 5, hands one over straight away
  // — its half held until Anna picks hers — while the turn stays Anna's.
  @Test
  void aBotAnswersItsTeammatesAsk_atOnce_withoutWaitingForItsTurnOrTheAskersPick()
      throws InterruptedException {
    String table = GameRegistry.createNewGame("bots-" + UUID.randomUUID(), "bots", 4);
    GameSession game = GameRegistry.getGame(table);
    try {
      GameState teams = game.getGameState();
      KeezenGameOptions.apply(
          teams, Map.of("botCount", 2, "teamPlay", true, "teamCardTrade", true));
      teams.addPlayer(new Player("anna", "Anna"));
      teams.addPlayer(new Player("bram", "Bram"));
      teams.seatBots(List.of());
      teams.start(false);
      String annasBot = teams.teammateOf("anna");
      game.getCardsDeck().setHandForTesting(annasBot,
          List.of(new Card().suit(0).value(13).uuid(1), new Card().suit(0).value(1).uuid(2),
              new Card().suit(0).value(5).uuid(3)));
      assertEquals("anna", teams.getPlayerIdTurn());
      assertTrue(teams.requestTrade("anna"));

      driver.ensureDriving(table);

      waitUntil(() -> teams.getPendingTradeFor("anna").getAnsweredCard() != null);
      Card handedOver = teams.getPendingTradeFor("anna").getAnsweredCard();
      assertTrue(Set.of(1, 13).contains(handedOver.getValue()), "a King or Ace: " + handedOver);
      assertEquals(null, teams.getPendingTradeFor("anna").getOfferedCard(), "Anna has not picked");
      assertEquals("anna", teams.getPlayerIdTurn());
    } finally {
      GameRegistry.removeGame(table);
    }
  }

  // A bot that can do nothing without a King or Ace asks its teammate for one, at the start of
  // its turn — before playing a card, which would close the round's chance to ask. Bram's bot
  // teammate is on turn with every pawn in its nest and a 4 and two 8s. With a King it would bring
  // a pawn out and walk it back 4, near its finish: so it keeps the 4, and offers an 8. Then it
  // waits for Bram's answer rather than play on.
  @Test
  void aBotThatCannotMove_asksItsTeammate_offeringTheCardItWouldMissLeast()
      throws InterruptedException {
    String table = GameRegistry.createNewGame("bots-" + UUID.randomUUID(), "bots", 4);
    GameSession game = GameRegistry.getGame(table);
    try {
      GameState teams = game.getGameState();
      KeezenGameOptions.apply(
          teams, Map.of("botCount", 2, "teamPlay", true, "teamCardTrade", true));
      teams.addPlayer(new Player("anna", "Anna"));
      teams.addPlayer(new Player("bram", "Bram"));
      teams.seatBots(List.of());
      teams.start(false);
      String bramsBot = teams.teammateOf("bram");
      List<Card> fourAndEights = List.of(new Card().suit(0).value(4).uuid(1),
          new Card().suit(0).value(8).uuid(2), new Card().suit(1).value(8).uuid(3));
      game.getCardsDeck().setHandForTesting(bramsBot, fourAndEights);
      teams.setPlayerIdTurn(bramsBot);

      driver.ensureDriving(table);

      waitUntil(() -> teams.getPendingTradeFor("bram") != null
          && teams.getPendingTradeFor("bram").getOfferedCard() != null);
      assertEquals(bramsBot, teams.getPendingTradeFor("bram").getRequesterId());
      assertEquals(8, teams.getPendingTradeFor("bram").getOfferedCard().getValue());
      Thread.sleep(300);
      assertEquals(bramsBot, teams.getPlayerIdTurn(), "waiting for Bram's answer");
      assertEquals(3, game.getCardsDeck().getCardsForPlayer(bramsBot).size());
    } finally {
      GameRegistry.removeGame(table);
    }
  }

  // A bot that asked waits for the answer, but not forever. When Bram hands over a King, his bot
  // teammate brings a pawn out with it. When nobody answers — here within 300 ms, in a real game
  // 30 seconds — it gives up asking and plays on: unable to move, it forfeits, and the turn
  // passes. Either way the table goes on.
  @Test
  void aBotThatAsked_playsWithTheAnswer_orGivesUpAfterTheWaitAndPlaysOn()
      throws InterruptedException {
    String table = GameRegistry.createNewGame("bots-" + UUID.randomUUID(), "bots", 4);
    GameSession game = GameRegistry.getGame(table);
    try {
      GameState teams = teamTable(game);
      String bramsBot = teams.teammateOf("bram");
      Card king = new Card().suit(0).value(13).uuid(9);
      game.getCardsDeck().setHandForTesting("bram", List.of(king));
      game.getCardsDeck()
          .setHandForTesting(bramsBot, List.of(new Card().suit(0).value(8).uuid(1)));
      teams.setPlayerIdTurn(bramsBot);
      BotTurnDriver patient = new BotTurnDriver(pushes, 0, 300);

      patient.ensureDriving(table);
      waitUntil(() -> teams.getPendingTradeFor("bram") != null
          && teams.getPendingTradeFor("bram").getOfferedCard() != null);
      assertTrue(teams.acceptTrade("bram", king));
      patient.ensureDriving(table); // as the trade endpoint does after Bram's answer

      waitUntil(() -> !bramsBot.equals(teams.getPlayerIdTurn()));
      assertTrue(teams.getPawns().stream().anyMatch(p ->
          p.getPlayerId().equals(bramsBot) && p.getCurrentTileId().getTileNr() >= 0));

      // Next round's ask, this time unanswered.
      String annasBot = teams.teammateOf("anna");
      game.getCardsDeck()
          .setHandForTesting(annasBot, List.of(new Card().suit(0).value(8).uuid(2)));
      teams.setPlayerIdTurn(annasBot);
      patient.ensureDriving(table);
      waitUntil(() -> teams.getPendingTradeFor("anna") != null);

      waitUntil(() -> !annasBot.equals(teams.getPlayerIdTurn()));
      assertEquals(null, teams.getPendingTradeFor("anna"), "the ask is gone");
      assertTrue(game.getCardsDeck().getCardsForPlayer(annasBot).isEmpty(), "it forfeited");
    } finally {
      GameRegistry.removeGame(table);
    }
  }

  // Asking does not end a bot's turn, and the rules let a declined ask be asked again. A bot
  // that did so asked, was told "can't give it", and asked again, for as long as anyone kept
  // declining; with a bot teammate, declining at once each time, the game got stuck. So a bot asks
  // once: declined, it plays on with what it holds. Bram declines; his bot teammate, unable to move
  // with an 8, forfeits at once, rather than ask again and wait the minute for an answer.
  @Test
  void aBotWhoseAskIsDeclined_doesNotAskAgain_butPlaysOn() throws InterruptedException {
    String table = GameRegistry.createNewGame("bots-" + UUID.randomUUID(), "bots", 4);
    GameSession game = GameRegistry.getGame(table);
    try {
      GameState teams = teamTable(game);
      String bramsBot = teams.teammateOf("bram");
      game.getCardsDeck()
          .setHandForTesting(bramsBot, List.of(new Card().suit(0).value(8).uuid(1)));
      teams.setPlayerIdTurn(bramsBot);
      BotTurnDriver aMinuteToAnswer = new BotTurnDriver(pushes, 0, 60_000);

      aMinuteToAnswer.ensureDriving(table);
      waitUntil(() -> teams.getPendingTradeFor("bram") != null
          && teams.getPendingTradeFor("bram").getOfferedCard() != null);
      assertTrue(teams.rejectTrade("bram"));
      aMinuteToAnswer.ensureDriving(table); // as the trade endpoint does after Bram's answer

      waitUntil(() -> !bramsBot.equals(teams.getPlayerIdTurn()));
      assertEquals(null, teams.getPendingTradeFor("bram"), "no second ask");
      assertTrue(game.getCardsDeck().getCardsForPlayer(bramsBot).isEmpty(), "it forfeited");
    } finally {
      GameRegistry.removeGame(table);
    }
  }

  // Two bots that are teammates trade between themselves, with no one to wait for. Anna sits
  // with three bots; the two bots opposite each other make a team. One of them, on turn with every
  // pawn in its nest and only an 8, asks; its teammate, holding a King and an Ace, hands one over
  // at once; and with it the first brings a pawn out — all in one go, without a person's answer.
  @Test
  void twoBotsThatAreTeammates_tradeBetweenThemselves_withoutAnyoneWaiting()
      throws InterruptedException {
    String table = GameRegistry.createNewGame("bots-" + UUID.randomUUID(), "bots", 4);
    GameSession game = GameRegistry.getGame(table);
    try {
      GameState teams = game.getGameState();
      KeezenGameOptions.apply(
          teams, Map.of("botCount", 3, "teamPlay", true, "teamCardTrade", true));
      teams.addPlayer(new Player("anna", "Anna"));
      teams.seatBots(List.of());
      teams.start(false);
      String asker = teams.getPlayers().stream()
          .map(Player::getId)
          .filter(id -> teams.isBot(id) && teams.isBot(teams.teammateOf(id)))
          .findFirst()
          .orElseThrow();
      String giver = teams.teammateOf(asker);
      Card eight = new Card().suit(0).value(8).uuid(1);
      game.getCardsDeck().setHandForTesting(asker, List.of(eight));
      game.getCardsDeck().setHandForTesting(giver,
          List.of(new Card().suit(0).value(13).uuid(2), new Card().suit(0).value(1).uuid(3)));
      teams.setPlayerIdTurn(asker);

      driver.ensureDriving(table);

      waitUntil(() -> !asker.equals(teams.getPlayerIdTurn()));
      assertTrue(teams.getPawns().stream().anyMatch(p ->
          p.getPlayerId().equals(asker) && p.getCurrentTileId().getTileNr() >= 0), "a pawn out");
      List<Card> giversHand = game.getCardsDeck().getCardsForPlayer(giver);
      assertTrue(giversHand.contains(eight), "the 8 changed hands");
    } finally {
      GameRegistry.removeGame(table);
    }
  }

  /** A team game of four: Anna and Bram, each with a bot for a teammate, trading allowed. */
  private static GameState teamTable(GameSession game) {
    GameState teams = game.getGameState();
    KeezenGameOptions.apply(
        teams, Map.of("botCount", 2, "teamPlay", true, "teamCardTrade", true));
    teams.addPlayer(new Player("anna", "Anna"));
    teams.addPlayer(new Player("bram", "Bram"));
    teams.seatBots(List.of());
    teams.start(false);
    return teams;
  }

  // While the Pi trains, it publishes better weights now and then, and the game takes them up at
  // a bot's next move, without a restart. The bot has a 5, and two pawns it could move with it:
  // one 3 short of its finish lane, which the 5 brings in, and one just past its start. Weights
  // that dislike the finish lane move the other pawn; once weights that like it are published,
  // in the middle of the game, the bot's next 5 brings its pawn in.
  @Test
  void weightsPublishedDuringTheGame_playTheBotsNextMove(@TempDir Path dir)
      throws InterruptedException {
    BotWeights avoidsTheLane = new BotWeights(1, -100, 0, 0, 0, 0, 0, 0, 0);
    BotWeights seeksTheLane = new BotWeights(1, 100, 0, 0, 0, 0, 0, 0, 0);
    Path published = dir.resolve("play-weights.json");
    BotTurnDriver training = new BotTurnDriver(pushes, 0, 30_000,
        new PlayWeights(published, avoidsTheLane));
    PawnId nearlyIn = new PawnId(bot, 0);
    PawnId pastStart = new PawnId(bot, 1);

    botToMoveWithAFive(nearlyIn, pastStart, 1);
    training.ensureDriving(sessionId);
    waitUntil(() -> "anna".equals(gameState.getPlayerIdTurn()));
    assertEquals(new PositionKey(bot, 8), gameState.getPawn(pastStart).getCurrentTileId());

    TrainedWeights.save(seeksTheLane, published);
    botToMoveWithAFive(nearlyIn, pastStart, 2);
    training.ensureDriving(sessionId);
    waitUntil(() -> "anna".equals(gameState.getPlayerIdTurn()));
    assertTrue(gameState.getPawn(nearlyIn).getCurrentTileId().getTileNr() >= 16, "in its lane");
  }

  /** The bot on turn with a 5: one pawn 3 short of its finish lane, one 3 past its start. */
  private void botToMoveWithAFive(PawnId nearlyIn, PawnId pastStart, int cardUuid) {
    gameState.movePawn(
        new Pawn(bot, nearlyIn, new PositionKey("anna", 13), new PositionKey(bot, -1)));
    gameState.movePawn(new Pawn(bot, pastStart, new PositionKey(bot, 3), new PositionKey(bot, -2)));
    gameState.setPlayerIdTurn(bot);
    session.getCardsDeck().setHandForTesting(
        bot, List.of(new Card().suit(0).value(5).uuid(cardUuid)));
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
