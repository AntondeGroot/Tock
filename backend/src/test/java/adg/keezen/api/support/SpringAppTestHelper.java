package adg.keezen.api.support;

import adg.Application;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

public class SpringAppTestHelper {

  private static ConfigurableApplicationContext context;

  /** Start the app once for the whole run; later calls find it already running. */
  public static synchronized void startApp() {
    if (context != null) {
      return;
    }

    SpringApplication app = new SpringApplication(Application.class);
    // `test` enables the /test/** seeding hooks (TestResetController); `realCardDeck` sets up the
    // game "123" that /test/reset resets. Both are absent in production, so the hooks don't exist
    // there.
    app.setAdditionalProfiles("realCardDeck", "test");
    // Bots play at once in tests: no pause for people to follow.
    app.setDefaultProperties(Map.of("server.port", "4200", "keezen.bots.pause-ms", "0"));
    context = app.run();
  }

  public static synchronized void stopApp() {
    if (context != null) {
      context.close();
      context = null;
    }
  }

  public static void resetGameState() {
    HttpClient client = HttpClient.newHttpClient();
    HttpRequest request =
        HttpRequest.newBuilder()
            .uri(URI.create("http://localhost:4200/test/reset"))
            .POST(HttpRequest.BodyPublishers.noBody())
            .build();

    try {
      client.send(request, HttpResponse.BodyHandlers.ofString());
    } catch (Exception ignored) {
    }
  }
}