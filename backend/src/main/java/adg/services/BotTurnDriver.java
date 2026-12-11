package adg.services;

import static com.adg.openapi.model.MoveResult.CAN_MAKE_MOVE;
import static com.adg.openapi.model.TempMessageType.MAKE_MOVE;

import adg.bots.HandPlan;
import adg.bots.PlayWeights;
import adg.bots.TradeAnswer;
import adg.bots.TradeAsk;
import adg.bots.TrainedWeights;
import adg.keezen.GameRegistry;
import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.keezen.TradeRequest;
import adg.processing.ForfeitDispatch;
import adg.processing.LegalMoves.LegalMove;
import adg.processing.MoveDispatch;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveResponse;
import jakarta.annotation.PreDestroy;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Plays the bots' turns, and answers for them when their teammate asks for a King or Ace. Whenever
 * a bot may have something to do — the game started, someone moved, forfeited, left or asked —
 * call {@link #ensureDriving}: on a background thread, the bot pauses a moment, so the people at
 * the table can follow, and then answers the ask ({@link TradeAnswer}) or makes the move its
 * {@link HandPlan} picks, or forfeits, through the same rules as a person's request, and the new
 * state is pushed to everyone. That repeats until no bot has anything left to do.
 *
 * <p>A bot's move holds the game's lock, as every request does, but its pause does not: a
 * person's request is never kept waiting by a bot that is only thinking.
 */
@Service
public class BotTurnDriver {

  private static final Logger log = LoggerFactory.getLogger(BotTurnDriver.class);

  private final SseEmitterService sseEmitterService;
  private final long pauseMs;
  private final long answerWaitMs;
  private final PlayWeights weights;
  private final ExecutorService threads = Executors.newCachedThreadPool(runnable -> {
    Thread thread = new Thread(runnable, "bot-turns");
    thread.setDaemon(true);
    return thread;
  });
  /** The games a driver is running for now: one at a time per game. */
  private final Set<String> driving = ConcurrentHashMap.newKeySet();
  /** For the bots waiting on an answer to their ask: when they asked, by "session:bot". */
  private final Map<String, Long> askedAt = new ConcurrentHashMap<>();
  private final ScheduledExecutorService timers = Executors.newSingleThreadScheduledExecutor(
      runnable -> {
        Thread thread = new Thread(runnable, "bot-answer-timer");
        thread.setDaemon(true);
        return thread;
      });

  /**
   * @param pauseMs how long a bot waits before each move: long enough to follow, 0 in tests
   * @param answerWaitMs how long a bot that asked its teammate for a King or Ace waits for the
   *     answer, before it gives up asking and plays on
   * @param weightsFile where a training run publishes the weights to play with; empty for the
   *     weights built into the game
   */
  @Autowired
  public BotTurnDriver(
      SseEmitterService sseEmitterService,
      @Value("${keezen.bots.pause-ms:1500}") long pauseMs,
      @Value("${keezen.bots.answer-wait-ms:30000}") long answerWaitMs,
      @Value("${keezen.bots.weights-file:}") String weightsFile) {
    this(sseEmitterService, pauseMs, answerWaitMs, new PlayWeights(
        weightsFile.isBlank() ? null : Path.of(weightsFile), TrainedWeights.forGames()));
  }

  /** A driver whose bots play with {@code weights}, read again before every move. */
  public BotTurnDriver(SseEmitterService sseEmitterService, long pauseMs, long answerWaitMs,
      PlayWeights weights) {
    this.sseEmitterService = sseEmitterService;
    this.pauseMs = pauseMs;
    this.answerWaitMs = answerWaitMs;
    this.weights = weights;
  }

  /** A driver whose bots play with the built-in weights and wait {@code answerWaitMs}. */
  public BotTurnDriver(SseEmitterService sseEmitterService, long pauseMs, long answerWaitMs) {
    this(sseEmitterService, pauseMs, answerWaitMs,
        new PlayWeights(null, TrainedWeights.forGames()));
  }

  /** A driver whose bots wait the usual 30 seconds for an answer to their ask. */
  public BotTurnDriver(SseEmitterService sseEmitterService, long pauseMs) {
    this(sseEmitterService, pauseMs, 30_000);
  }

  /** Play the bots' turns in this game, if it is a bot's turn; does nothing if one is playing. */
  public void ensureDriving(String sessionId) {
    if (!driving.add(sessionId)) return;
    threads.submit(() -> {
      boolean stoppedAtAPerson = false;
      try {
        stoppedAtAPerson = drive(sessionId);
      } catch (RuntimeException e) {
        log.error("Bot turns stopped: sessionId={}", sessionId, e);
      } finally {
        driving.remove(sessionId);
      }
      // A person may have moved just as this driver saw them on turn and was about to stop: their
      // request found it still running, and so started none. Look once more, now it has stopped —
      // but not after a refused move, which would only be refused again.
      if (stoppedAtAPerson && botsHaveWork(GameRegistry.getGame(sessionId))) {
        ensureDriving(sessionId);
      }
    });
  }

  /**
   * Answer the bots' asks and play their turns until no bot has anything left to do, or the game
   * is over or gone: then true. False when the game refused what a bot did, or the driver was
   * told to stop.
   */
  private boolean drive(String sessionId) {
    while (botsHaveWork(GameRegistry.getGame(sessionId))) {
      if (!pause()) return false;
      GameSession session = GameRegistry.getGame(sessionId);
      if (session == null) return true;
      synchronized (session) {
        String asked = botToAnswer(session);
        boolean done;
        if (asked != null) {
          done = answer(sessionId, session, asked);
        } else if (botOnTurn(session)) {
          done = playOneTurn(sessionId, session);
        } else {
          return true;
        }
        if (!done) {
          // Nothing changed: going on would only try the same again, without end.
          log.error("Bot refused, bots stopped: sessionId={} botId={}",
              sessionId, asked != null ? asked : session.getGameState().getPlayerIdTurn());
          return false;
        }
      }
    }
    return true;
  }

  /**
   * Answer the ask of {@code botId}'s teammate: hand over a King or Ace it can spare, or decline.
   * False if the game took neither answer.
   */
  private boolean answer(String sessionId, GameSession session, String botId) {
    GameState gameState = session.getGameState();
    String asker = gameState.getPendingTradeFor(botId).getRequesterId();
    List<Card> hand = List.copyOf(session.getCardsDeck().getCardsForPlayer(botId));
    Optional<Card> gift = TradeAnswer.of(gameState, botId, hand, asker);
    boolean answered = gift.isPresent() && gameState.acceptTrade(botId, gift.get())
        || gameState.rejectTrade(botId);
    if (answered) sseEmitterService.push(sessionId, session);
    return answered;
  }

  /** A bot whose teammate has asked it for a King or Ace, and that has not answered yet. */
  private static String botToAnswer(GameSession session) {
    GameState gameState = session.getGameState();
    if (!gameState.hasStarted()) return null;
    for (var player : gameState.getPlayers()) {
      String id = player.getId();
      TradeRequest ask = gameState.isBot(id) ? gameState.getPendingTradeFor(id) : null;
      if (ask != null && id.equals(ask.getTeammateId()) && ask.getAnsweredCard() == null) {
        return id;
      }
    }
    return null;
  }

  private boolean botsHaveWork(GameSession session) {
    return session != null && (botToAnswer(session) != null || botOnTurn(session));
  }

  /**
   * The bot on turn asks its teammate for a King or Ace, if it can do nothing without one; else it
   * makes its move, or forfeits. False if the game refused it.
   */
  private boolean playOneTurn(String sessionId, GameSession session) {
    GameState gameState = session.getGameState();
    String botId = gameState.getPlayerIdTurn();
    List<Card> hand = List.copyOf(session.getCardsDeck().getCardsForPlayer(botId));
    HandPlan handPlan = new HandPlan(weights.current()); // newly published weights play at once
    if (waitingForAnAnswer(gameState, botId)) {
      // Asked, and no answer within the wait: give up asking, and play on with what it holds. (A
      // bot only asks when it cannot move, so it will forfeit, which clears the ask anyway; taking
      // it back first keeps that from resting on the forfeit.)
      gameState.cancelTrade(botId);
      askedAt.remove(askKey(session, botId));
      sseEmitterService.push(sessionId, session);
    } else {
      // An earlier ask this turn is settled: answered, or declined. Declined, the rules would let
      // it ask again, but the answer would be the same, and asking again got games stuck.
      boolean askedAlready = askedAt.remove(askKey(session, botId)) != null;
      Optional<Card> offer = askedAlready
          ? Optional.empty()
          : new TradeAsk(handPlan).offerFor(gameState, botId, hand);
      if (offer.isPresent()) {
        boolean asked =
            gameState.requestTrade(botId) && gameState.offerTradeCard(botId, offer.get());
        if (asked) {
          askedAt.put(askKey(session, botId), System.currentTimeMillis());
          timers.schedule(() -> ensureDriving(sessionId), answerWaitMs, TimeUnit.MILLISECONDS);
          sseEmitterService.push(sessionId, session);
        }
        return asked;
      }
    }
    Optional<LegalMove> move = handPlan.of(gameState, botId, hand);
    boolean played;
    if (move.isPresent()) {
      MoveResponse response =
          MoveDispatch.dispatch(gameState, botId, move.get().toRequest(botId, MAKE_MOVE));
      played = response != null && CAN_MAKE_MOVE.equals(response.getResult());
      if (played) session.setLastMoveResponse(response);
    } else {
      played = ForfeitDispatch.forfeit(session, botId) == ForfeitDispatch.Outcome.FORFEITED;
    }
    if (played) sseEmitterService.push(sessionId, session);
    return played;
  }

  /**
   * Whether a bot is on turn, and free to act: not waiting for the answer to its own ask — unless
   * it has waited long enough, and is to give up asking.
   */
  private boolean botOnTurn(GameSession session) {
    if (session == null) return false;
    GameState gameState = session.getGameState();
    String onTurn = gameState.getPlayerIdTurn();
    return gameState.hasStarted()
        && !gameState.isGameOver()
        && gameState.isBot(onTurn)
        && (!waitingForAnAnswer(gameState, onTurn) || waitedLongEnough(session, onTurn));
  }

  private boolean waitedLongEnough(GameSession session, String botId) {
    Long asked = askedAt.get(askKey(session, botId));
    return asked == null || System.currentTimeMillis() - asked >= answerWaitMs;
  }

  private static String askKey(GameSession session, String botId) {
    return session.getSessionId() + ":" + botId;
  }

  /** Whether {@code botId} has asked its teammate for a King or Ace, and had no answer yet. */
  private static boolean waitingForAnAnswer(GameState gameState, String botId) {
    TradeRequest ask = gameState.getPendingTradeFor(botId);
    return ask != null && botId.equals(ask.getRequesterId()) && ask.getAnsweredCard() == null;
  }

  /** Wait the pause between bot moves; false if told to stop meanwhile. */
  private boolean pause() {
    if (pauseMs <= 0) return true;
    try {
      Thread.sleep(pauseMs);
      return true;
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return false;
    }
  }

  @PreDestroy
  void stop() {
    threads.shutdownNow();
    timers.shutdownNow();
  }
}
