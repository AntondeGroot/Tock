package adg.bots.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import adg.bots.BotWeights;
import adg.bots.TrainedWeights;
import adg.bots.training.BotTrainer.Outcome;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * {@link Yardstick}: how the trained weights do against the hand-made ones — the line in the graph
 * that shows whether training helps.
 */
class YardstickTest {

  // Every third generation, the best weights so far play the hand-made ones. Always on the same
  // deals, so the measurements differ only by how the weights play, not by the cards. Each
  // measurement is a line: when, and the trained weights' wins and losses.
  @Test
  void everyFewGenerations_theBestPlaysTheHandMadeWeights_onTheSameDealsEachTime(@TempDir Path dir)
      throws IOException {
    Instant[] now = {Instant.parse("2026-12-10T12:00:00Z")};
    BotTrainer.Match challengerWinsInAnHour = (challenger, best, seed) -> {
      now[0] = now[0].plus(Duration.ofHours(1));
      return new Outcome(1, 0);
    };
    List<BotWeights> bestAfterEach = new ArrayList<>();
    BotTrainer trainer = new BotTrainer(challengerWinsInAnHour, 1, 0.2, () -> now[0]);

    List<BotWeights> measured = new ArrayList<>();
    List<BotWeights> against = new ArrayList<>();
    List<Long> deals = new ArrayList<>();
    Iterator<Outcome> results = List.of(new Outcome(60, 40), new Outcome(70, 30)).iterator();
    BotTrainer.Match measure = (trained, handMade, seed) -> {
      measured.add(trained);
      against.add(handMade);
      deals.add(seed);
      return results.next();
    };
    Path file = dir.resolve("yardstick.csv");
    Path play = dir.resolve("play-weights.json");
    Yardstick yardstick = new Yardstick(measure, 3, 42, file, play, () -> now[0]);

    trainer.train(new TrainingState(BotWeights.DEFAULT, 0), 7, generation -> {
      bestAfterEach.add(generation.state().best());
      yardstick.accept(generation);
    });

    assertEquals(List.of(bestAfterEach.get(2), bestAfterEach.get(5)), measured);
    assertEquals(List.of(BotWeights.DEFAULT, BotWeights.DEFAULT), against);
    assertEquals(List.of(42L, 42L), deals);
    assertEquals(List.of(
        "generation,time,wins,losses",
        "3,2026-12-10T15:00:00Z,60,40",
        "6,2026-12-10T18:00:00Z,70,30"), Files.readAllLines(file));
  }

  // While training goes on, games on the Pi play with the weights in play-weights.json. Luck
  // makes the best weights so far wander, so weights are published only when they beat the
  // hand-made ones, and measured better than ever before in the run. That still holds after a
  // restart: the earlier measurements are in the yardstick's file.
  @Test
  void weightsArePublishedForGames_onlyWhenTheyMeasureBetterThanEverBefore(@TempDir Path dir) {
    Iterator<Outcome> results = List.of(new Outcome(45, 55), new Outcome(60, 40),
        new Outcome(55, 45), new Outcome(58, 42), new Outcome(65, 35)).iterator();
    BotTrainer.Match measure = (trained, handMade, seed) -> results.next();
    Path file = dir.resolve("yardstick.csv");
    Path play = dir.resolve("play-weights.json");
    Yardstick yardstick = new Yardstick(measure, 1, 42, file, play, Instant::now);
    List<BotWeights> weights = new ArrayList<>();
    for (int i = 0; i < 5; i++) weights.add(BotWeights.DEFAULT.mutated(new Random(i), 0.3));

    yardstick.measure(new TrainingState(weights.get(0), 0));
    assertFalse(Files.exists(play), "45%: no better than the hand-made weights");
    yardstick.measure(new TrainingState(weights.get(1), 1));
    assertEquals(weights.get(1), TrainedWeights.load(play), "60%: the best measured yet");
    yardstick.measure(new TrainingState(weights.get(2), 2));
    assertEquals(weights.get(1), TrainedWeights.load(play), "55% is less than 60%");

    Yardstick restarted = new Yardstick(measure, 1, 42, file, play, Instant::now);
    restarted.measure(new TrainingState(weights.get(3), 3));
    assertEquals(weights.get(1), TrainedWeights.load(play), "58% is less than 60% before");
    restarted.measure(new TrainingState(weights.get(4), 4));
    assertEquals(weights.get(4), TrainedWeights.load(play), "65%: the best measured yet");
  }
}
