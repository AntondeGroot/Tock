package adg.bots.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import adg.bots.BotWeights;
import adg.bots.training.BotTrainer.Generation;
import adg.bots.training.BotTrainer.Outcome;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * {@link BotTrainer}: trains weights by matches between them. Its matches here are stand-ins that
 * decide at once, so the trainer's own rule — keep only what wins — is what is tested, not bots.
 */
class BotTrainerTest {

  // The trainer keeps a nudged set of weights only when it wins its match. When every challenger
  // loses, it ends exactly where it started. When a match only rewards a higher weight for
  // progress, every weights it keeps had more of it than the ones before — it never steps back.
  @Test
  void theTrainerKeepsNudgedWeightsOnlyWhenTheyWin_soItNeverStepsBack() {
    BotTrainer.Match alwaysLost = (challenger, best, seed) -> new Outcome(0, 1);
    BotWeights unchanged = new BotTrainer(alwaysLost, 1, 0.2)
        .train(BotWeights.DEFAULT, 20);
    assertEquals(BotWeights.DEFAULT, unchanged);

    List<Double> kept = new ArrayList<>();
    BotTrainer.Match moreProgressWins = (challenger, best, seed) -> {
      boolean better = challenger.progress() > best.progress();
      if (better) kept.add(challenger.progress());
      return better ? new Outcome(1, 0) : new Outcome(0, 1);
    };
    BotWeights trained = new BotTrainer(moreProgressWins, 1, 0.2)
        .train(BotWeights.DEFAULT, 20);

    assertTrue(trained.progress() > BotWeights.DEFAULT.progress());
    assertEquals(kept.getLast(), trained.progress());
    for (int i = 1; i < kept.size(); i++) assertTrue(kept.get(i) > kept.get(i - 1));
  }

  // Training runs for days on a Raspberry Pi, which may restart meanwhile. The trainer saves where
  // it stands after every generation, and a run resumed from that file goes on exactly as it would
  // have: ten generations in one go end on the same weights as four, a restart, and six more.
  @Test
  void aRunResumedFromItsSavedState_endsWhereAnUnbrokenRunEnds(@TempDir Path dir) {
    BotTrainer.Match byTheDeal = (challenger, best, seed) ->
        Math.floorMod(seed, 3) == 0 ? new Outcome(1, 0) : new Outcome(0, 1);
    BotWeights unbroken = new BotTrainer(byTheDeal, 5, 0.2).train(BotWeights.DEFAULT, 10);

    Path saved = dir.resolve("training-state.json");
    Consumer<Generation> save = generation -> generation.state().save(saved);
    new BotTrainer(byTheDeal, 5, 0.2).train(new TrainingState(BotWeights.DEFAULT, 0), 4, save);
    TrainingState resumed = new BotTrainer(byTheDeal, 5, 0.2)
        .train(TrainingState.load(saved), 10, save);

    assertEquals(10, resumed.generation());
    assertEquals(unbroken, resumed.best());
    assertNotEquals(BotWeights.DEFAULT, unbroken, "some challenger won along the way");
  }

  // "Train for 3 hours", where every match here takes an hour. The run starts at 12:00, so it ends
  // at 15:00. After the first generation the power goes off, for half an hour. The resumed run
  // keeps the end time it started with: a new 3 hours from 13:30 would end at 16:30, one more
  // generation. It never cuts a generation off: the one that starts at 14:30 still finishes.
  @Test
  void aRunToldToTrainUntilATime_stopsAtTheFirstGenerationAfterIt_alsoAfterARestart(
      @TempDir Path dir) {
    Instant[] now = {Instant.parse("2026-12-10T12:00:00Z")};
    BotTrainer.Match anHourEach = (challenger, best, seed) -> {
      now[0] = now[0].plus(Duration.ofHours(1));
      return new Outcome(0, 1);
    };
    BotTrainer trainer = new BotTrainer(anHourEach, 1, 0.2, () -> now[0]);
    Path saved = dir.resolve("training-state.json");

    TrainingState start = TrainingState.begin(BotWeights.DEFAULT, now[0], Duration.ofHours(3));
    assertThrows(IllegalStateException.class, () -> trainer.train(start, generation -> {
      generation.state().save(saved);
      throw new IllegalStateException("the power goes off");
    }));
    now[0] = now[0].plus(Duration.ofMinutes(30));
    TrainingState resumed =
        trainer.train(TrainingState.load(saved), generation -> generation.state().save(saved));

    assertEquals(3, resumed.generation());
    assertEquals(Instant.parse("2026-12-10T15:30:00Z"), now[0]);
  }
}
