package adg.bots.training.run;

import adg.bots.BotWeights;
import adg.bots.TrainedWeights;
import adg.bots.training.BotTrainer.Generation;
import adg.bots.training.BotTrainer;
import adg.bots.training.ProgressLog;
import adg.bots.training.TrainingState;
import adg.bots.training.Yardstick;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.InstantSource;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A whole training run, kept in one folder: its state, its progress, its yardstick and, at the
 * end, the trained weights. Started with the same settings after every restart of the Raspberry
 * Pi: the first start begins the run, every later one resumes it from {@value #STATE} and keeps
 * its end time.
 */
public final class TrainingRun {

  static final String STATE = "state.json";
  static final String TRAINED_WEIGHTS = "trained-weights.json";
  /** The weights games on the Pi play with meanwhile: the best measured so far. */
  static final String PLAY_WEIGHTS = "play-weights.json";

  /** How far a nudge moves a weight, at most. */
  private static final double STRENGTH = 0.2;
  /** The yardstick's deals: the same in every run, so runs can be compared too. */
  private static final long YARDSTICK_DEALS = 2026;

  private static final Logger LOG = LoggerFactory.getLogger(TrainingRun.class);

  /**
   * @param dir the run's folder
   * @param duration how long a new run trains; a resumed run keeps its own end time
   * @param yardstickEvery measure against the hand-made weights every this many generations
   * @param startFrom the weights a new run starts from; without, the hand-made ones
   */
  public record Settings(
      Path dir, Duration duration, int yardstickEvery, Optional<Path> startFrom) {}

  private final Settings settings;
  private final BotTrainer.Match match;
  private final BotTrainer.Match yardstickMatch;
  private final InstantSource clock;

  public TrainingRun(Settings settings, BotTrainer.Match match, BotTrainer.Match yardstickMatch,
      InstantSource clock) {
    this.settings = settings;
    this.match = match;
    this.yardstickMatch = yardstickMatch;
    this.clock = clock;
  }

  /** Trains until the run's end time, and returns where it ended. */
  public TrainingState run() {
    Path stateFile = settings.dir().resolve(STATE);
    Yardstick yardstick = new Yardstick(yardstickMatch, settings.yardstickEvery(),
        YARDSTICK_DEALS, settings.dir().resolve(Yardstick.FILE),
        settings.dir().resolve(PLAY_WEIGHTS), clock);
    TrainingState from;
    if (Files.exists(stateFile)) {
      from = TrainingState.load(stateFile);
      LOG.info("Resuming at generation {}, training until {}", from.generation(), from.endsAt());
    } else {
      from = TrainingState.begin(startWeights(), clock.instant(), settings.duration());
      from.save(stateFile);
      yardstick.measure(from);
      LOG.info("Starting a new run, training until {}", from.endsAt());
    }

    ProgressLog progress = new ProgressLog(settings.dir().resolve(ProgressLog.FILE), clock);
    // The seed comes from the saved end time: different for every run, the same when resumed.
    BotTrainer trainer = new BotTrainer(match, from.endsAt().toEpochMilli(), STRENGTH, clock);
    TrainingState end = trainer.train(from, generation -> {
      generation.state().save(stateFile);
      progress.accept(generation);
      yardstick.accept(generation);
      log(generation);
    });
    Path trainedWeights = settings.dir().resolve(TRAINED_WEIGHTS);
    TrainedWeights.save(end.best(), trainedWeights);
    TrainingReport.write(settings.dir(), end, clock.instant(), trainedWeights);
    LOG.info("Training finished after {} generations: see {}", end.generation(),
        settings.dir().resolve(TrainingReport.FILE));
    return end;
  }

  private BotWeights startWeights() {
    return settings.startFrom().map(TrainedWeights::load).orElse(BotWeights.DEFAULT);
  }

  private static void log(Generation generation) {
    LOG.info("Generation {}: challenger {}-{}, {}", generation.state().generation(),
        generation.outcome().challengerWins(), generation.outcome().bestWins(),
        generation.challengerKept() ? "challenger takes over" : "best kept");
  }
}
