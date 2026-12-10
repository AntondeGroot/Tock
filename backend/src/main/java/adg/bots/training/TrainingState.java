package adg.bots.training;

import adg.bots.BotWeights;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import tools.jackson.databind.json.JsonMapper;

/**
 * Where a training run stands: the best weights so far, after how many generations, and when the
 * run ends. Saved after every generation, so a run that stops — a Raspberry Pi restarting —
 * carries on from there, until the end time set when it began.
 */
public record TrainingState(BotWeights best, int generation, Instant endsAt) {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  /** A state with no end time: for a run counted in generations. */
  public TrainingState(BotWeights best, int generation) {
    this(best, generation, Instant.MAX);
  }

  /** A run that begins {@code now} with {@code start}, and trains for {@code duration}. */
  public static TrainingState begin(BotWeights start, Instant now, Duration duration) {
    return new TrainingState(start, 0, now.plus(duration));
  }

  /** The state after one more generation, ending with {@code best}. */
  TrainingState next(BotWeights best) {
    return new TrainingState(best, generation + 1, endsAt);
  }

  public void save(Path file) {
    JSON.writerWithDefaultPrettyPrinter().writeValue(file.toFile(), this);
  }

  public static TrainingState load(Path file) {
    return JSON.readValue(file.toFile(), TrainingState.class);
  }
}
