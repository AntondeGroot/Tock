package adg.bots.training;

import static org.junit.jupiter.api.Assertions.assertEquals;

import adg.bots.BotWeights;
import adg.bots.training.BotTrainer.Outcome;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Iterator;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** {@link ProgressLog}: the line per generation that check.sh shows and graph.py draws. */
class ProgressLogTest {

  // Each generation adds a line: when it finished, how the match went, and which weights went
  // on: the challenger only when it won, so a draw keeps the best. The run stops after two
  // generations, the Pi restarts, and the resumed run adds to the same file: the header once,
  // every generation once, in order.
  @Test
  void eachGenerationAddsALine_andAResumedRunAddsToTheSameFile(@TempDir Path dir)
      throws IOException {
    Instant[] now = {Instant.parse("2026-12-10T12:00:00Z")};
    Iterator<Outcome> matches =
        List.of(new Outcome(3, 1), new Outcome(1, 3), new Outcome(2, 2)).iterator();
    BotTrainer.Match anHourEach = (challenger, best, seed) -> {
      now[0] = now[0].plus(Duration.ofHours(1));
      return matches.next();
    };
    BotTrainer trainer = new BotTrainer(anHourEach, 1, 0.2, () -> now[0]);
    Path saved = dir.resolve("state.json");
    Path progress = dir.resolve("progress.csv");

    ProgressLog firstLog = new ProgressLog(progress, () -> now[0]);
    trainer.train(new TrainingState(BotWeights.DEFAULT, 0), 2, generation -> {
      generation.state().save(saved);
      firstLog.accept(generation);
    });
    ProgressLog resumedLog = new ProgressLog(progress, () -> now[0]);
    trainer.train(TrainingState.load(saved), 3, resumedLog);

    assertEquals(List.of(
        "generation,time,challengerWins,bestWins,kept",
        "1,2026-12-10T13:00:00Z,3,1,challenger",
        "2,2026-12-10T14:00:00Z,1,3,best",
        "3,2026-12-10T15:00:00Z,2,2,best"), Files.readAllLines(progress));
  }
}
