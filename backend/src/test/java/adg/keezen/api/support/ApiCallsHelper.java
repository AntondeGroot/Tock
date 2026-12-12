package adg.keezen.api.support;

import com.adg.openapi.model.NewGameRequest;
import com.adg.openapi.model.Player;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

//todo: make methods and class variables static
public class ApiCallsHelper {

  private final RestClient restClient;
  private final String baseUrl = "http://localhost:4200";

  private static final ParameterizedTypeReference<Map<String, Object>> MAP_TYPE =
      new ParameterizedTypeReference<>() {};
  private static final ParameterizedTypeReference<List<Map<String, Object>>> LIST_TYPE =
      new ParameterizedTypeReference<>() {};

  public ApiCallsHelper() {
    this.restClient = RestClient.create();
  }

  // ---------- GAMES ----------
  public List<Map<String, Object>> getAllGames() {
    return get(baseUrl + "/games", LIST_TYPE);
  }

  public String createNewGame(String roomName, int maxPlayers) {
    return createNewGameWithOptions(roomName, maxPlayers, Map.of());
  }

  public String createNewGameWithOptions(String roomName, int maxPlayers, Map<String, Object> options) {
    NewGameRequest request = new NewGameRequest();
    request.setRoomName(roomName);
    request.setMaxPlayers(maxPlayers);
    options.forEach(request::putGameOptionsItem);
    return postJson(baseUrl + "/games", request).get("sessionId").toString();
  }

  /**
   * Start a game the way the room does — POST /games/{id}, seats shuffled — with {@code body} as
   * the start request, or none when null. Returns the response's status code.
   */
  public int startGame(String sessionId, Object body) {
    var request = restClient.post().uri(baseUrl + "/games/" + sessionId);
    if (body != null) request = request.contentType(MediaType.APPLICATION_JSON).body(body);
    return request.retrieve()
        .onStatus(status -> true, (req, res) -> { }) // any status is an answer here, not an error
        .toBodilessEntity()
        .getStatusCode()
        .value();
  }

  public void startGameForTesting(String sessionId) {
    post(baseUrl + "/test/start-game/" + sessionId);
  }

  public void stopGame(String sessionId) {
    delete(baseUrl + "/games/" + sessionId);
  }

  // ---------- PLAYERS ----------
  public List<Map<String, Object>> getAllPlayersInGame(String sessionId) {
    String url =
        UriComponentsBuilder.fromUriString(baseUrl + "/games/{sessionId}/players")
            .buildAndExpand(sessionId)
            .toString();
    return get(url, LIST_TYPE);
  }

  public String addPlayerToGame(String sessionId, Player player) {
    return postJson(baseUrl + "/games/" + sessionId + "/players", player).get("playerId").toString();
  }

  // ---------- MOVES ----------
  public Map<String, Object> makeMove(
      String sessionId, String playerId, Map<String, Object> moveRequest) {
    return postJson(baseUrl + "/moves/" + sessionId + "/" + playerId, moveRequest);
  }

  public Map<String, Object> checkMove(
      String sessionId, String playerId, Map<String, Object> moveRequest) {
    return postJson(baseUrl + "/moves/" + sessionId + "/" + playerId + "/test", moveRequest);
  }

  /** Returns the raw response so callers can assert the status (200 body / 204 empty / 404 throws). */
  public ResponseEntity<Map<String, Object>> getLastMove(String sessionId) {
    return restClient.get().uri(baseUrl + "/moves/" + sessionId + "/last").retrieve().toEntity(MAP_TYPE);
  }

  // ---------- CARDS ----------
  public Map<String, Object> getPubliclyAvailableCardInformation(String sessionId) {
    return get(baseUrl + "/cards/" + sessionId, MAP_TYPE);
  }

  public List<Map<String, Object>> getPlayerCards(String sessionId, String playerId) {
    return get(baseUrl + "/cards/" + sessionId + "/" + playerId, LIST_TYPE);
  }

  public void playerForfeits(String sessionId, String playerId) {
    delete(baseUrl + "/cards/" + sessionId + "/" + playerId);
  }

  public int leaveGame(String sessionId, String playerId) {
    String url = baseUrl + "/games/" + sessionId + "/players/" + playerId;
    return restClient.delete().uri(url).retrieve().toBodilessEntity().getStatusCode().value();
  }

  public void setCardForPlayer(String playerId, int cardValue) {
    post(baseUrl + "/test/set-card/" + playerId + "/" + cardValue);
  }

  public void setCardForPlayer(String sessionId, String playerId, int cardValue) {
    post(baseUrl + "/test/set-card/" + sessionId + "/" + playerId + "/" + cardValue);
  }

  public void setOnlyCardForPlayer(String sessionId, String playerId, int cardValue) {
    post(baseUrl + "/test/set-only-card/" + sessionId + "/" + playerId + "/" + cardValue);
  }

  /** Replaces the player's whole hand with these card values; each card's uuid is its value. */
  public void setHandForPlayer(String sessionId, String playerId, int... cardValues) {
    String values =
        Arrays.stream(cardValues)
            .mapToObj(String::valueOf)
            .collect(Collectors.joining(","));
    post(baseUrl + "/test/set-hand/" + sessionId + "/" + playerId + "/" + values);
  }

  public void simulateMustPlayTimeout(String sessionId) {
    post(baseUrl + "/test/simulate-must-play-timeout/" + sessionId);
  }

  public void setPawnPosition(String sessionId, String playerId, int pawnNr, String sectionOwnerId, int tileNr) {
    post(baseUrl + "/test/set-pawn/" + sessionId + "/" + playerId + "/" + pawnNr + "/" + sectionOwnerId + "/" + tileNr);
  }

  // ---------- TRADE ----------
  /** Posts a team trade action (a TradeAction as JSON); throws on a refused action. */
  public void teamTrade(String sessionId, String tradeActionJson) {
    restClient.post()
        .uri(baseUrl + "/trade/" + sessionId)
        .contentType(MediaType.APPLICATION_JSON)
        .body(tradeActionJson)
        .retrieve()
        .toBodilessEntity();
  }

  // ---------- GAME STATES ----------
  public Map<String, Object> getGameState(String sessionId) {
    return get(baseUrl + "/gamestates/" + sessionId, MAP_TYPE);
  }

  public Map<String, Object> getGameDetails(String sessionId) {
    return get(baseUrl + "/games/" + sessionId, MAP_TYPE);
  }

  // ---------- HTTP ----------
  private <T> T get(String url, ParameterizedTypeReference<T> type) {
    return restClient.get().uri(url).retrieve().body(type);
  }

  private Map<String, Object> postJson(String url, Object body) {
    return restClient.post()
        .uri(url)
        .contentType(MediaType.APPLICATION_JSON)
        .body(body)
        .retrieve()
        .body(MAP_TYPE);
  }

  private void post(String url) {
    restClient.post().uri(url).retrieve().toBodilessEntity();
  }

  private void delete(String url) {
    restClient.delete().uri(url).retrieve().toBodilessEntity();
  }
}
