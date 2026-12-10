package adg.services.preview;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** {@link TrainingPageController}: the training page at /preview/training. */
class TrainingPageControllerTest {

  private static final String NO_RUN = "No training run here yet";

  // The page is there on every Keezen, but only the Pi trains. Where nothing trains — no folder
  // set, as on a laptop — or before a run has written anything, the page says so, plainly: no
  // tiles of zeros, no empty charts. It still opens fine, as a page, not as an error.
  @Test
  void whereNoRunHasWrittenAnything_thePageSaysSo(@TempDir Path emptyFolder) {
    for (String folder : new String[] {"", emptyFolder.toString()}) {
      var response = new TrainingPageController(folder).page();

      assertEquals(200, response.getStatusCode().value());
      String html = response.getBody();
      assertTrue(html.contains(NO_RUN), "says there is no run, for folder '" + folder + "'");
      assertFalse(html.contains("class=\"tile\""), "no tiles of zeros");
      assertFalse(html.contains("<svg"), "no empty charts");
    }
  }
}
