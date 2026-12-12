package adg.keezen.api.support;

import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

public class SpringAppSuiteExtension implements BeforeAllCallback {

  private static final ExtensionContext.Namespace NAMESPACE =
      ExtensionContext.Namespace.create(SpringAppSuiteExtension.class);

  @Override
  public void beforeAll(ExtensionContext context) {
    context.getRoot()
        .getStore(NAMESPACE)
        .computeIfAbsent("spring-app", key -> new SpringAppResource(), SpringAppResource.class);
  }

  /** JUnit closes AutoCloseable values in the root store once the whole run is done. */
  private static class SpringAppResource implements AutoCloseable {
    private boolean started = false;

    private SpringAppResource() {
      SpringAppTestHelper.startRealApp(); // or startRealApp()
      started = true;
    }

    @Override
    public void close() {
      if (started) {
        SpringAppTestHelper.stopApp();
      }
    }
  }
}