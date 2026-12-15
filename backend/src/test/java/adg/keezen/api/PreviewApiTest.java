package adg.keezen.api;

import static org.junit.jupiter.api.Assertions.*;

import adg.keezen.api.support.ApiTestBase;
import adg.keezen.api.support.SpringAppTestHelper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * Smoke tests for the preview HTML endpoints.
 * Every scenario must return 200 with an HTML body containing player links and
 * a back-link to the list. Unknown scenarios must return 404.
 */
class PreviewApiTest extends ApiTestBase {

  private final RestClient rest = RestClient.create();
  private final String base = SpringAppTestHelper.baseUrl() + "/preview/";

  private static final List<String> SCENARIOS = List.of(
      "2-players", "3-players", "4-players", "5-players", "8-players", "team", "8-players-teams", "medals", "game-end", "cards",
      "large-4-players", "large-6-players", "large-7-players");

  @Test
  void allScenarios_return200_withHtmlBody() {
    for (String scenario : SCENARIOS) {
      ResponseEntity<String> resp = rest.get().uri(base + scenario).retrieve().toEntity(String.class);
      assertEquals(200, resp.getStatusCode().value(),
          "Expected 200 for: " + scenario);
      String body = resp.getBody();
      assertNotNull(body, "Null body for: " + scenario);
      assertTrue(body.contains("sessionid"),
          "Expected player link with sessionId for: " + scenario);
      assertTrue(body.contains("back to list"),
          "Expected back-link for: " + scenario);
    }
  }

  @Test
  void listPage_returns200_withAllScenarioLinks() {
    ResponseEntity<String> resp = rest.get().uri(SpringAppTestHelper.baseUrl() + "/preview").retrieve().toEntity(String.class);
    assertEquals(200, resp.getStatusCode().value());
    String body = resp.getBody();
    assertNotNull(body);
    for (String scenario : SCENARIOS) {
      assertTrue(body.contains(scenario),
          "Landing page missing link to: " + scenario);
    }
  }

  @Test
  void cardsScenario_hasPlayerLink_forActivePlayer() {
    ResponseEntity<String> resp = rest.get().uri(base + "cards").retrieve().toEntity(String.class);
    String body = resp.getBody();
    assertNotNull(body);
    assertTrue(body.contains("your turn"), "Expected active-player label in cards scenario");
    assertTrue(body.contains("btn primary"), "Expected gold primary button for active player");
  }

  @Test
  void medalsScenario_hasPlayerLinks_forAllThreePlayers() {
    ResponseEntity<String> resp = rest.get().uri(base + "medals").retrieve().toEntity(String.class);
    String body = resp.getBody();
    assertNotNull(body);
    assertTrue(body.contains("Player 1"), "Expected Player 1 link");
    assertTrue(body.contains("Player 2"), "Expected Player 2 link");
    assertTrue(body.contains("Player 3"), "Expected Player 3 link");
  }

  @Test
  void unknownScenario_returns404() {
    assertThrows(HttpClientErrorException.NotFound.class,
        () -> rest.get().uri(base + "nonexistent").retrieve().toEntity(String.class));
  }

  /**
   * The large-board scenarios open the game straight on the large board: every player link carries
   * largeboard=1, which the app reads for that visit. The usual scenarios leave the player's own
   * setting alone.
   */
  @Test
  void largeBoardScenarios_openOnTheLargeBoard_andOthersDoNot() {
    for (String scenario : List.of("large-4-players", "large-6-players", "large-7-players")) {
      String body = rest.get().uri(base + scenario).retrieve().body(String.class);
      assertNotNull(body, "Null body for: " + scenario);
      long links = body.split("sessionid=", -1).length - 1L;
      long largeLinks = body.split("largeboard=1", -1).length - 1L;
      assertTrue(links > 0, "Expected player links for: " + scenario);
      assertEquals(links, largeLinks, "Every player link should open the large board: " + scenario);
    }
    String usual = rest.get().uri(base + "4-players").retrieve().body(String.class);
    assertNotNull(usual);
    assertFalse(usual.contains("largeboard"), "The usual scenarios keep the player's own setting");
  }
}
