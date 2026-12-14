package adg.services.bots;

import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.keezen.TradeRequest;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * The bots' asks to their teammate for a King or Ace: which bot has an ask to answer, which is
 * waiting for an answer, and when each asked, so that a bot left without an answer gives up asking
 * once it has waited long enough — and is woken up then, to do so.
 */
final class BotAsks {

  private final long answerWaitMs;
  /** When the bots asked, by "session:bot". */
  private final Map<String, Long> askedAt = new ConcurrentHashMap<>();
  private final ScheduledExecutorService timers = Executors.newSingleThreadScheduledExecutor(
      runnable -> {
        Thread thread = new Thread(runnable, "bot-answer-timer");
        thread.setDaemon(true);
        return thread;
      });

  /** @param answerWaitMs how long a bot waits for the answer to its ask */
  BotAsks(long answerWaitMs) {
    this.answerWaitMs = answerWaitMs;
  }

  /** {@code botId} asked just now: run {@code wakeUp} when its wait is over. */
  void asked(GameSession session, String botId, Runnable wakeUp) {
    askedAt.put(key(session, botId), System.currentTimeMillis());
    timers.schedule(wakeUp, answerWaitMs, TimeUnit.MILLISECONDS);
  }

  /** Forget the ask of {@code botId}; whether it had asked. */
  boolean forget(GameSession session, String botId) {
    return askedAt.remove(key(session, botId)) != null;
  }

  /** Whether {@code botId} has waited long enough for an answer, or has no ask to wait for. */
  boolean waitedLongEnough(GameSession session, String botId) {
    Long asked = askedAt.get(key(session, botId));
    return asked == null || System.currentTimeMillis() - asked >= answerWaitMs;
  }

  /** A bot whose teammate has asked it for a King or Ace, and that has not answered yet. */
  static String botToAnswer(GameSession session) {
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

  /** Whether {@code botId} has asked its teammate for a King or Ace, and had no answer yet. */
  static boolean waitingForAnAnswer(GameState gameState, String botId) {
    TradeRequest ask = gameState.getPendingTradeFor(botId);
    return ask != null && botId.equals(ask.getRequesterId()) && ask.getAnsweredCard() == null;
  }

  void stop() {
    timers.shutdownNow();
  }

  private static String key(GameSession session, String botId) {
    return session.getSessionId() + ":" + botId;
  }
}
