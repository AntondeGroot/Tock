package adg.bots;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** {@link PlayWeights}: the weights bots play with, as the trainer on the Pi publishes them. */
class PlayWeightsTest {

  // While the Pi trains, it publishes the best weights so far to a file; the game reads that file
  // when a bot plays, so new weights are used without restarting the server. Before the first
  // weights are published, or after a new run sets them aside, the bots play with the weights
  // built into the game. A file that cannot be read keeps the weights read last.
  @Test
  void botsPlayWithThePublishedWeights_pickingUpNewOnesWithoutARestart(@TempDir Path dir)
      throws IOException {
    BotWeights builtIn = BotWeights.DEFAULT.mutated(new Random(1), 0.3);
    BotWeights published = BotWeights.DEFAULT.mutated(new Random(2), 0.3);
    BotWeights better = BotWeights.DEFAULT.mutated(new Random(3), 0.3);
    Path file = dir.resolve("play-weights.json");
    PlayWeights weights = new PlayWeights(file, builtIn);

    assertEquals(builtIn, weights.current(), "nothing published yet");
    TrainedWeights.save(published, file);
    assertEquals(published, weights.current());
    TrainedWeights.save(better, file);
    assertEquals(better, weights.current(), "picked up without a restart");
    Files.writeString(file, "{ not weights");
    assertEquals(better, weights.current(), "an unreadable file keeps the last weights");
    Files.delete(file);
    assertEquals(builtIn, weights.current(), "set aside for a new run");
  }
}
