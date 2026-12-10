package adg.bots;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** {@link TrainedWeights}: the weights training leaves, saved, and played with. */
class TrainedWeightsTest {

  // A training run ends by saving the weights it found; saved and loaded again, they are the
  // same. The game plays with the weights in its trained-weights file when there is one — here a
  // test file in its place — and with the hand-set weights when there is none.
  @Test
  void trainedWeights_areSavedAndLoadedAlike_andPlayedWithWhenThere(@TempDir Path dir) {
    BotWeights trained = BotWeights.DEFAULT.mutated(new Random(3), 0.2);
    Path file = dir.resolve("trained-weights.json");

    TrainedWeights.save(trained, file);

    assertEquals(trained, TrainedWeights.load(file));
    assertEquals(new BotWeights(1.5, 12.0, 0.25, 2.5, 0.5, 0.9, 0.6, 7.0, 9.0),
        TrainedWeights.fromClasspath("bots/test-weights.json"));
    assertEquals(BotWeights.DEFAULT, TrainedWeights.fromClasspath("bots/no-such-weights.json"));
  }
}
