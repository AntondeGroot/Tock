package adg.keezen.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import adg.keezen.api.support.ApiCallsHelper;
import adg.keezen.api.support.BaseUnitTest;
import com.adg.openapi.model.Player;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Starting a game with bots, the way the room does it: the botCount game option says how many,
 * and the start request brings the robot faces they wear.
 */
class StartGameWithBotsApiTest extends BaseUnitTest {

  private final ApiCallsHelper api = new ApiCallsHelper();

  // The room asks for two bots when it creates the game, and hands out robot faces when it starts
  // it, along with where to report the end of the game. One person joins; the started game has
  // three players, the two bots wearing the faces handed out. A caller that starts the game the
  // old way, without a body, gets its bots too — only without faces.
  @Test
  void startingAGame_seatsTheBotsTheRoomAskedFor_wearingTheRobotFacesItHandsOut() {
    String withFaces = gameForOnePersonAndTwoBots();
    Map<String, Object> start =
        Map.of("botProfilePics", List.of(40, 41), "callbackUrl", "http://room.example/finished");

    assertEquals(200, api.startGame(withFaces, start));

    assertEquals(Map.of("Anna", "none", "Computer 1", "40", "Computer 2", "41"),
        facesByName(withFaces));

    String withoutBody = gameForOnePersonAndTwoBots();
    assertEquals(200, api.startGame(withoutBody, null));
    assertEquals(Map.of("Anna", "none", "Computer 1", "none", "Computer 2", "none"),
        facesByName(withoutBody));
  }

  // A game needs two players. A person alone in the room cannot start one — but with a single bot
  // asked for, they can: people and bots together make two. The room creates the game as it does
  // for any game: with the number of people in it as maxPlayers — one here. That limits the people
  // who may join; the bots come on top.
  @Test
  void aPersonAlone_cannotStartAGame_butCanWithABot() {
    String alone = api.createNewGameWithOptions(
        "alone-" + UUID.randomUUID().toString().substring(0, 8), 1, Map.of());
    api.addPlayerToGame(alone, new Player("anna", "Anna"));
    assertEquals(422, api.startGame(alone, null));
    assertEquals(1, api.getAllPlayersInGame(alone).size());

    String withABot = api.createNewGameWithOptions(
        "with-a-bot-" + UUID.randomUUID().toString().substring(0, 8), 1, Map.of("botCount", 1));
    api.addPlayerToGame(withABot, new Player("anna", "Anna"));
    assertEquals(200, api.startGame(withABot, null));
    assertEquals(2, api.getAllPlayersInGame(withABot).size());
  }

  private String gameForOnePersonAndTwoBots() {
    String sessionId = api.createNewGameWithOptions(
        "bots-" + UUID.randomUUID().toString().substring(0, 8), 1, Map.of("botCount", 2));
    api.addPlayerToGame(sessionId, new Player("anna", "Anna"));
    return sessionId;
  }

  /** Each player's name, with the profile picture they wear — "none" for no picture. */
  private Map<String, String> facesByName(String sessionId) {
    Map<String, String> faces = new HashMap<>();
    for (Map<String, Object> player : api.getAllPlayersInGame(sessionId)) {
      Object pic = player.get("profilePic");
      faces.put((String) player.get("name"), pic == null ? "none" : pic.toString());
    }
    return faces;
  }
}
