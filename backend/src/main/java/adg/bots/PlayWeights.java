package adg.bots;

import java.nio.file.Files;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The weights bots play with while a training run on the Raspberry Pi goes on: the ones it
 * publishes to a file (see {@code adg.bots.training.Yardstick}), read again whenever a bot plays,
 * so better weights are used without restarting the server. The file is tiny and a bot's search
 * costs far more than reading it, so it is simply read each time.
 *
 * <p>Without the file, the bots play with the weights built into the game. A file that cannot be
 * read — it should not happen, the trainer replaces it in one step — keeps the weights read last.
 */
public final class PlayWeights {

  private static final Logger LOG = LoggerFactory.getLogger(PlayWeights.class);

  private final Path file;
  private final BotWeights builtIn;
  private BotWeights lastRead;

  /**
   * @param file where the weights are published; null when none are, outside the Pi
   * @param builtIn the weights without a published file
   */
  public PlayWeights(Path file, BotWeights builtIn) {
    this.file = file;
    this.builtIn = builtIn;
    this.lastRead = builtIn;
  }

  /** The weights for a bot's next move. */
  public synchronized BotWeights current() {
    if (file == null || !Files.exists(file)) {
      lastRead = builtIn;
      return builtIn;
    }
    try {
      lastRead = TrainedWeights.load(file);
    } catch (RuntimeException e) {
      LOG.warn("Could not read the bots' weights from {}; playing on with the last ones", file, e);
    }
    return lastRead;
  }
}
