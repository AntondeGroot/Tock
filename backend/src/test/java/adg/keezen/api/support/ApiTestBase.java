package adg.keezen.api.support;

import org.junit.jupiter.api.extension.ExtendWith;

/**
 * The base of the API tests: they run against the one Spring app the test run starts, on a free
 * port ({@link SpringAppTestHelper#baseUrl()}).
 * Each test creates its own games, so no test sees another's.
 */
@ExtendWith(SpringAppSuiteExtension.class)
public abstract class ApiTestBase {}
