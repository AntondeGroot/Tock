package adg.keezen.api.support;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * The base of the API tests: they run against the one Spring app the test run starts, on port 4200,
 * with every game reset before each test.
 */
@ExtendWith(SpringAppSuiteExtension.class)
public abstract class ApiTestBase {
  @BeforeEach
  void resetState() {
    SpringAppTestHelper.resetGameState();
  }
}
