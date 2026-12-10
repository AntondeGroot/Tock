package adg.services;

import adg.keezen.GameSession;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Tells the game room when a game is over: a POST to the {@code callbackUrl} the room gave when it
 * started the game. The room then returns to its lobby straight away, so it no longer offers to
 * "continue" a game everyone has finished — even when a player's browser never sends its leave.
 */
@Component
public class GameFinishedCallback {

  private static final Logger log = LoggerFactory.getLogger(GameFinishedCallback.class);

  /** Sends the POST to the room. */
  public interface RoomCall {
    void post(String url);
  }

  private final RoomCall roomCall;
  private final Map<String, String> waiting = new ConcurrentHashMap<>();

  @Autowired
  public GameFinishedCallback() {
    this(url -> RestClient.create().post().uri(url).retrieve().toBodilessEntity());
  }

  public GameFinishedCallback(RoomCall roomCall) {
    this.roomCall = roomCall;
  }

  /** Remembers where to call when this game is over; a game started without one is never called. */
  public void register(String sessionId, String callbackUrl) {
    if (callbackUrl != null && !callbackUrl.isBlank()) waiting.put(sessionId, callbackUrl);
  }

  /**
   * After any change to the game: calls the room if the game is now over, the first time only. A
   * room that cannot be reached is logged and given up on: this runs inside the game's last move,
   * which must not fail for it.
   */
  public void afterChange(String sessionId, GameSession session) {
    if (!session.getGameState().isGameOver()) return;
    String url = waiting.remove(sessionId);
    if (url == null) return;
    try {
      roomCall.post(url);
      log.info("Game-finished callback sent: sessionId={}", sessionId);
    } catch (RuntimeException e) {
      log.warn("Game-finished callback failed: sessionId={} url={}: {}", sessionId, url, e.getMessage());
    }
  }
}
