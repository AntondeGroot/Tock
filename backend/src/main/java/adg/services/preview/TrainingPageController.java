package adg.services.preview;

import adg.bots.training.page.TrainingPage;
import java.nio.file.Path;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** How the bot training on the Pi is going, at /preview/training: see {@link TrainingPage}. */
@RestController
public class TrainingPageController {

  private final Optional<Path> trainingDir;

  /**
   * @param trainingDir the folder the trainer writes its files to (bot-training/start.sh); blank
   *     where nothing trains
   */
  public TrainingPageController(@Value("${keezen.bots.training-dir:}") String trainingDir) {
    this.trainingDir =
        trainingDir.isBlank() ? Optional.empty() : Optional.of(Path.of(trainingDir));
  }

  @GetMapping("/preview/training")
  public ResponseEntity<String> page() {
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_TYPE, MediaType.TEXT_HTML_VALUE + ";charset=UTF-8")
        .header(HttpHeaders.CACHE_CONTROL, "no-store")
        .body(trainingDir.map(TrainingPage::html).orElseGet(TrainingPage::noRun));
  }
}
