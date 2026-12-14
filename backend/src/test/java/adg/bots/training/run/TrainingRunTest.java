package adg.bots.training.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import adg.bots.BotWeights;
import adg.bots.TrainedWeights;
import adg.bots.training.BotTrainer.Outcome;
import adg.bots.training.BotTrainer;
import adg.bots.training.TrainingState;
import java.io.IOException;
import java.lang.reflect.RecordComponent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** {@link TrainingRun}: a whole training run in a folder, as the Raspberry Pi runs it. */
class TrainingRunTest {

  // The Pi starts the trainer with the same settings after every restart. The first start begins
  // a run from the weights it is given, to end in 3 hours. The power goes off during the second
  // generation, for half an hour; the next start resumes the saved run and keeps its end time,
  // rather than training 3 more hours. When the run ends, its weights are written in the format
  // the game reads.
  @Test
  void aRestartedTrainerResumesTheSavedRunUntilItsEndTime_thenWritesTheWeightsForTheGame(
      @TempDir Path dir) {
    Instant[] now = {Instant.parse("2026-12-10T12:00:00Z")};
    boolean[] powerOn = {true};
    List<BotWeights> bestPlayed = new ArrayList<>();
    BotTrainer.Match anHourEach = (challenger, best, seed) -> {
      if (!powerOn[0]) throw new IllegalStateException("the power goes off");
      bestPlayed.add(best);
      now[0] = now[0].plus(Duration.ofHours(1));
      return new Outcome(1, 0);
    };
    BotTrainer.Match yardstick = (trained, handMade, seed) -> new Outcome(1, 1);
    BotWeights given = BotWeights.DEFAULT.mutated(new Random(7), 0.5);
    Path givenFile = dir.resolve("start-weights.json");
    TrainedWeights.save(given, givenFile);
    TrainingRun.Settings settings =
        new TrainingRun.Settings(dir, Duration.ofHours(3), 2, Optional.of(givenFile));

    BotTrainer.Match cutAfterOne = (challenger, best, seed) -> {
      Outcome outcome = anHourEach.play(challenger, best, seed);
      powerOn[0] = false;
      return outcome;
    };
    TrainingRun interrupted = new TrainingRun(settings, cutAfterOne, yardstick, () -> now[0]);
    assertThrows(IllegalStateException.class, interrupted::run);
    now[0] = now[0].plus(Duration.ofMinutes(30));
    powerOn[0] = true;
    TrainingState end = new TrainingRun(settings, anHourEach, yardstick, () -> now[0]).run();

    assertEquals(given, bestPlayed.getFirst(), "the run began from the given weights");
    assertEquals(3, end.generation());
    assertEquals(Instant.parse("2026-12-10T15:30:00Z"), now[0]);
    assertEquals(end.best(), TrainedWeights.load(dir.resolve("trained-weights.json")));
    assertNotEquals(given, end.best(), "the challengers won, so the weights moved on");
  }

  // At the end the run writes a report, for check.sh to show: how long it trained, how often a
  // challenger took over, how the trained weights did against the hand-made ones at the start
  // and at the last measurement, and each weight before and after.
  @Test
  void atTheEndTheRunReportsWhatItDid_andHowTheWeightsChanged(@TempDir Path dir)
      throws IOException {
    Instant[] now = {Instant.parse("2026-12-10T12:00:00Z")};
    Iterator<Outcome> matches =
        List.of(new Outcome(3, 1), new Outcome(1, 3), new Outcome(4, 0)).iterator();
    BotTrainer.Match anHourEach = (challenger, best, seed) -> {
      now[0] = now[0].plus(Duration.ofHours(1));
      return matches.next();
    };
    Iterator<Outcome> measurements = List.of(new Outcome(50, 50), new Outcome(60, 40)).iterator();
    BotTrainer.Match yardstick = (trained, handMade, seed) -> measurements.next();
    TrainingRun.Settings settings =
        new TrainingRun.Settings(dir, Duration.ofHours(3), 2, Optional.empty());

    TrainingState end = new TrainingRun(settings, anHourEach, yardstick, () -> now[0]).run();

    List<String> report = Files.readAllLines(dir.resolve("report.txt"));
    assertEquals(List.of(
        "Training finished at 2026-12-10T15:00:00Z, after 3 generations.",
        "Games played: 12",
        "Times a challenger took over: 2",
        "Against the hand-made weights: 50.0% at the start, 60.0% at generation 2"),
        report.subList(0, 4));
    RecordComponent[] names = BotWeights.class.getRecordComponents();
    for (int i = 0; i < names.length; i++) {
      String name = names[i].getName();
      List<String> row = report.stream()
          .map(line -> String.join(" ", line.strip().split("\\s+")))
          .filter(line -> line.startsWith(name + " ")).toList();
      assertEquals(List.of(String.format(Locale.ROOT, "%s %.3f %.3f",
          name, BotWeights.DEFAULT.values()[i], end.best().values()[i])), row);
    }
    assertTrue(report.contains("Trained weights: " + dir.resolve("trained-weights.json")));
  }
}
