package adg.keezen.api.support;

import adg.Application;
import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

public class SpringAppTestHelper {

  private static ConfigurableApplicationContext context;
  private static int port;

  /** Start the app once for the whole run; later calls find it already running. */
  public static synchronized void startApp() {
    if (context != null) {
      return;
    }

    SpringApplication app = new SpringApplication(Application.class);
    // `test` enables the /test/** seeding hooks (TestResetController). Production runs without it,
    // so the hooks don't exist there.
    app.setAdditionalProfiles("test");
    // Bots play at once in tests: no pause for people to follow.
    app.setDefaultProperties(Map.of("keezen.bots.pause-ms", "0"));
    // Port 0: the system picks a free port, so a test run never clashes with a deploy or e2e
    // backend on 4200, nor with a second test run. A command-line argument, because a default
    // property would lose to the port in application.yaml.
    context = app.run("--server.port=0");
    port = Integer.parseInt(context.getEnvironment().getRequiredProperty("local.server.port"));
  }

  /** Where the test app answers, e.g. "http://localhost:54321"; starts it if it is not running. */
  public static synchronized String baseUrl() {
    startApp();
    return "http://localhost:" + port;
  }

  public static synchronized void stopApp() {
    if (context != null) {
      context.close();
      context = null;
    }
  }
}
