package adg.services.api;

import adg.keezen.GameRegistry;
import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.keezen.KeezenGameOptions;
import adg.services.GameFinishedCallback;
import adg.services.bots.BotTurnDriver;
import adg.services.sse.SseEmitterService;
import com.adg.openapi.api.GamesApiDelegate;
import com.adg.openapi.model.GameCreatedResponse;
import com.adg.openapi.model.GameInfo;
import com.adg.openapi.model.NewGameRequest;
import com.adg.openapi.model.Player;
import com.adg.openapi.model.PlayerAddedResponse;
import com.adg.openapi.model.StartGameRequest;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
public class GamesApiDelegateImpl implements GamesApiDelegate {

  /** The fewest players a game is started with: people and bots together. */
  private static final int MIN_PLAYERS = 2;

  private static final Logger log = LoggerFactory.getLogger(GamesApiDelegateImpl.class);

  @Autowired
  private SseEmitterService sseEmitterService;

  @Autowired
  private BotTurnDriver botTurnDriver;

  @Autowired
  private GameFinishedCallback gameFinished;

  @Override
  public ResponseEntity<List<GameInfo>> getAllGames() {
    return new ResponseEntity<>(GameRegistry.getAllGames(), HttpStatus.OK);
  }

  @Override
  public ResponseEntity<GameCreatedResponse> createNewGame(NewGameRequest newGameRequest) {
    String roomName = newGameRequest.getRoomName();

    if (roomName == null || roomName.isBlank() || roomName.trim().length() < 3) {
      return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
    }

    String sessionID = UUID.randomUUID().toString();
    Integer maxPlayers = newGameRequest.getMaxPlayers();
    if (!GameRegistry.createIfNameFree(sessionID, roomName, maxPlayers)) {
      return new ResponseEntity<>(HttpStatus.CONFLICT); // a game waiting for players has that name
    }
    KeezenGameOptions.apply(
        GameRegistry.getGameOrThrow(sessionID).getGameState(), newGameRequest.getGameOptions());

    log.info("Game created: sessionId={} room='{}' maxPlayers={}", sessionID, roomName, maxPlayers);
    GameCreatedResponse response = new GameCreatedResponse(sessionID);
    return new ResponseEntity<>(response, HttpStatus.CREATED);
  }

  @Override
  public ResponseEntity<List<Player>> getAllPlayersInGame(String sessionId) {

    GameSession gameSession = Games.require(sessionId);
    ArrayList<Player> players = gameSession.getGameState().getPlayers();

    return new ResponseEntity<>(players, HttpStatus.OK);
  }

  @Override
  public ResponseEntity<PlayerAddedResponse> addPlayerToGame(String sessionId, Player player) {

    GameSession gameSession = Games.require(sessionId);
    GameState gameState = gameSession.getGameState();
    if (gameState.getNrPlayers() >= gameSession.getMaxPlayers()) {
      return new ResponseEntity<>(HttpStatus.CONFLICT);
    }

    if (gameState.hasStarted()) {
      return new ResponseEntity<>(HttpStatus.CONFLICT);
    }

    if (!gameState.addPlayer(player)) {
      return new ResponseEntity<>(HttpStatus.CONFLICT); // that id is already in the game
    }
    log.info("Player joined: sessionId={} playerId={} name='{}'", sessionId, player.getId(), player.getName());
    return ResponseEntity.status(HttpStatus.CREATED).body(new PlayerAddedResponse(player.getId()));
  }

  @Override
  public ResponseEntity<Void> startGame(String sessionId, StartGameRequest startGameRequest) {
    GameSession gameSession = Games.require(sessionId);
    GameState gameState = gameSession.getGameState();
    if (gameState.hasStarted()) {
      return new ResponseEntity<>(HttpStatus.CONFLICT);
    }

    // A game needs two players at least; a person alone may play once bots are seated with them.
    if (gameState.playersWithBots() < MIN_PLAYERS) {
      return new ResponseEntity<>(HttpStatus.UNPROCESSABLE_CONTENT);
    }

    // Bots join before the start, so seats and teams are dealt out to them like to anyone else.
    List<Integer> robotFaces =
        startGameRequest == null || startGameRequest.getBotProfilePics() == null
            ? List.of()
            : startGameRequest.getBotProfilePics();
    gameState.seatBots(robotFaces);
    gameState.start();
    if (startGameRequest != null) gameFinished.register(sessionId, startGameRequest.getCallbackUrl());
    botTurnDriver.ensureDriving(sessionId); // a bot may go first
    log.info("Game started: sessionId={} players={}", sessionId, gameState.getNrPlayers());
    return new ResponseEntity<>(HttpStatus.OK);
  }

  @Override
  public ResponseEntity<Void> leaveGame(String sessionId, String playerId) {
    GameSession gameSession = Games.require(sessionId);
    GameState gameState = gameSession.getGameState();
    gameState.processLeaveGame(playerId);
    gameSession.setLastMoveResponse(null);
    if (gameState.allPlayersHaveLeft()) {
      removeGame(sessionId);
      log.info("Game removed (all players left): sessionId={}", sessionId);
    } else {
      sseEmitterService.push(sessionId, gameSession);
      botTurnDriver.ensureDriving(sessionId); // a bot may be next
      log.info("Player left: sessionId={} playerId={}", sessionId, playerId);
    }
    return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
  }

  @Override
  public ResponseEntity<Void> stopGame(String sessionId) {
    GameSession gameSession = Games.require(sessionId);
    gameSession.getGameState().stop();
    removeGame(sessionId);
    return ResponseEntity.status(204).build();
  }

  /** Forgets the game and ends its players' streams, which would otherwise never close. */
  private void removeGame(String sessionId) {
    GameRegistry.removeGame(sessionId);
    sseEmitterService.closeStreams(sessionId);
  }

  @Override
  public ResponseEntity<GameInfo> getGame(String sessionId) {
    GameSession gameSession = Games.require(sessionId);
    GameState gameState = gameSession.getGameState();
    GameInfo gameInfo =
        new GameInfo(
            gameSession.getSessionId(),
            gameSession.getRoomName(),
            gameState.getNrPlayers(),
            gameSession.getMaxPlayers(),
            gameState.hasStarted() ? GameInfo.StatusEnum.IN_PROGRESS : GameInfo.StatusEnum.WAITING);
    return ResponseEntity.ok(gameInfo);
  }
}
