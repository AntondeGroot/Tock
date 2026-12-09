package adg.services;

import static com.adg.openapi.model.MoveResult.CAN_MAKE_MOVE;
import static com.adg.openapi.model.TempMessageType.MAKE_MOVE;

import adg.bots.BotWeights;
import adg.bots.HandPlan;
import adg.keezen.GameRegistry;
import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.processing.ForfeitDispatch;
import adg.processing.LegalMoves.LegalMove;
import adg.processing.MoveDispatch;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveResponse;
import jakarta.annotation.PreDestroy;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Plays the bots' turns. Whenever it may have become a bot's turn — the game started, someone
 * moved, forfeited or left — call {@link #ensureDriving}: on a background thread, the bot on turn
 * pauses a moment, so the people at the table can follow, and then makes the move its {@link
 * HandPlan} picks, or forfeits, through the same rules as a person's request, and the new state is
 * pushed to everyone. That repeats until a person is on turn again.
 *
 * <p>A bot's move holds the game's lock, as every request does, but its pause does not: a
 * person's request is never kept waiting by a bot that is only thinking.
 */
@Service
public class BotTurnDriver {

  private static final Logger log = LoggerFactory.getLogger(BotTurnDriver.class);

  private final SseEmitterService sseEmitterService;
  private final long pauseMs;
  private final HandPlan handPlan = new HandPlan(BotWeights.DEFAULT);
  private final ExecutorService threads = Executors.newCachedThreadPool(runnable -> {
    Thread thread = new Thread(runnable, "bot-turns");
    thread.setDaemon(true);
    return thread;
  });
  /** The games a driver is running for now: one at a time per game. */
  private final Set<String> driving = ConcurrentHashMap.newKeySet();

  /** @param pauseMs how long a bot waits before each move: long enough to follow, 0 in tests */
  public BotTurnDriver(
      SseEmitterService sseEmitterService, @Value("${keezen.bots.pause-ms:1500}") long pauseMs) {
    this.sseEmitterService = sseEmitterService;
    this.pauseMs = pauseMs;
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
      if (stoppedAtAPerson && botOnTurn(GameRegistry.getGame(sessionId))) {
        ensureDriving(sessionId);
      }
    });
  }

  /**
   * Play the bots' turns until a person is on turn, or the game is over or gone: then true. False
   * when the game refused a bot's turn, or the driver was told to stop.
   */
  private boolean drive(String sessionId) {
    while (botOnTurn(GameRegistry.getGame(sessionId))) {
      if (!pause()) return false;
      GameSession session = GameRegistry.getGame(sessionId);
      if (session == null) return true;
      synchronized (session) {
        if (!botOnTurn(session)) return true;
        if (!playOneTurn(sessionId, session)) {
          // The bot is still on turn: going on would only try the same again, without end.
          log.error("Bot turn refused, bots stopped: sessionId={} botId={}",
              sessionId, session.getGameState().getPlayerIdTurn());
          return false;
        }
      }
    }
    return true;
  }

  /** Make the bot on turn's move, or forfeit; false if the game refused both. */
  private boolean playOneTurn(String sessionId, GameSession session) {
    GameState gameState = session.getGameState();
    String botId = gameState.getPlayerIdTurn();
    List<Card> hand = List.copyOf(session.getCardsDeck().getCardsForPlayer(botId));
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

  private static boolean botOnTurn(GameSession session) {
    if (session == null) return false;
    GameState gameState = session.getGameState();
    return gameState.hasStarted()
        && !gameState.isGameOver()
        && gameState.isBot(gameState.getPlayerIdTurn());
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
  }
}
