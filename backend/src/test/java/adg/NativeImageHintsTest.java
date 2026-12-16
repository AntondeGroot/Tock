package adg;

import static org.junit.jupiter.api.Assertions.assertTrue;

import adg.bots.BotWeights;
import adg.bots.TrainedWeights;
import adg.bots.training.TrainingState;
import adg.services.sse.GameStatePush;
import com.adg.openapi.model.GameOption;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.predicate.RuntimeHintsPredicates;

/**
 * {@link NativeImageHints}: what a native image of the game is told to keep. These hints only take
 * effect in a native build, so a missing one doesn't fail any test on Java; it shows up there as a
 * file that isn't found, or JSON that comes back as empty objects.
 */
class NativeImageHintsTest {

  private RuntimeHints hints;

  @BeforeEach
  void setUp() {
    hints = new RuntimeHints();
    new NativeImageHints().registerHints(hints, getClass().getClassLoader());
  }

  // The models generated from the OpenAPI spec are found by scanning their package. GameOption is
  // the one a native image sent back as {} before: Jackson could not call its getters.
  @Test
  void registersEveryApiModelForJson() {
    assertTrue(
        RuntimeHintsPredicates.reflection().onMethodInvocation(GameOption.class, "getKey")
            .test(hints));
  }

  // Read from the classpath by name, which a native image doesn't see: without the hint the file is
  // left out, and the bots quietly play with the hand-set weights instead of the trained ones.
  @Test
  void registersTheTrainedWeightsFile() {
    assertTrue(
        RuntimeHintsPredicates.resource().forResource(TrainedWeights.RESOURCE).test(hints));
  }

  // Sent over SSE as an Object, so Spring's build-time analysis never sees its type: without the
  // hint every player's board would get the game state as {}.
  @Test
  void registersTheGameStatePushedOverSse() {
    assertTrue(
        RuntimeHintsPredicates.reflection()
            .onMethodInvocation(GameStatePush.class, "getCurrentPlayerId")
            .test(hints));
  }

  // Read and written as JSON outside any controller: the weights the trainer publishes and the bots
  // read before every move, and the state a training run carries on from. Both are records, so
  // their getters are named after their fields.
  @Test
  void registersTheBotFilesForJson() {
    var reflection = RuntimeHintsPredicates.reflection();
    assertTrue(reflection.onMethodInvocation(BotWeights.class, "progress").test(hints));
    assertTrue(reflection.onMethodInvocation(TrainingState.class, "best").test(hints));
  }
}
