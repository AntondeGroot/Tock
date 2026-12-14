package adg.bots.training.run;

import adg.bots.training.BotTrainer;
import java.nio.file.Path;
import java.time.Duration;
import java.time.InstantSource;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/**
 * Trains the bots' weights from the command line: what the Raspberry Pi's keezen-trainer service
 * runs (see bot-training/ in the repository). For example:
 *
 * <pre>
 * --dir /opt/keezen-trainer --for 3d --deals 50 --threads 2
 *   --yardstick-every 25 --yardstick-deals 200 [--confirm-deals 200]
 *   [--start-from start-weights.json]
 * </pre>
 *
 * <p>Started again after a restart, it resumes the run in {@code --dir} until its first end time.
 */
public final class TrainBots {

  /** How many turns a simulated game may take before it is called off without a winner. */
  private static final int MAX_TURNS = 5_000;

  private TrainBots() {}

  /**
   * The trainer's options.
   *
   * @param dir the run's folder
   * @param duration how long a new run trains
   * @param deals how many deals a training match plays, each twice
   * @param threads how many games are played side by side
   * @param yardstickEvery measure against the hand-made weights every this many generations
   * @param yardstickDeals how many deals that measurement plays, each twice
   * @param startFrom the weights a new run starts from, in the run's folder unless absolute
   * @param confirmDeals how many deals the longer match plays, each twice, that must back up a
   *     challenger's win of its training match (see {@link ConfirmedMatch}); without it, the
   *     training match decides on its own
   */
  public record Options(Path dir, Duration duration, int deals, int threads, int yardstickEvery,
      int yardstickDeals, Optional<Path> startFrom, OptionalInt confirmDeals) {

    private static final Set<String> REQUIRED = Set.of("--dir", "--for", "--deals", "--threads",
        "--yardstick-every", "--yardstick-deals");

    /**
     * Reads {@code --name value} pairs; every option but {@code --start-from} and {@code
     * --confirm-deals} is required.
     */
    public static Options parse(String[] args) {
      Map<String, String> given = new HashMap<>();
      for (int i = 0; i + 1 < args.length; i += 2) given.put(args[i], args[i + 1]);
      if (args.length % 2 != 0 || !given.keySet().containsAll(REQUIRED)) {
        throw new IllegalArgumentException("expected " + REQUIRED
            + " [--start-from <file>] [--confirm-deals <n>]");
      }
      Path dir = Path.of(given.get("--dir"));
      return new Options(dir, duration(given.get("--for")),
          Integer.parseInt(given.get("--deals")), Integer.parseInt(given.get("--threads")),
          Integer.parseInt(given.get("--yardstick-every")),
          Integer.parseInt(given.get("--yardstick-deals")),
          Optional.ofNullable(given.get("--start-from")).map(dir::resolve),
          given.containsKey("--confirm-deals")
              ? OptionalInt.of(Integer.parseInt(given.get("--confirm-deals")))
              : OptionalInt.empty());
    }

    /** {@code 3d}, {@code 12h} or {@code 90m}. */
    private static Duration duration(String text) {
      long amount = Long.parseLong(text.substring(0, text.length() - 1));
      return switch (text.charAt(text.length() - 1)) {
        case 'd' -> Duration.ofDays(amount);
        case 'h' -> Duration.ofHours(amount);
        case 'm' -> Duration.ofMinutes(amount);
        default -> throw new IllegalArgumentException("a duration like 3d, 12h or 90m: " + text);
      };
    }
  }

  public static void main(String[] args) {
    Options options = Options.parse(args);
    GameSimulator simulator = new GameSimulator(MAX_TURNS);
    TrainingRun.Settings settings = new TrainingRun.Settings(
        options.dir(), options.duration(), options.yardstickEvery(), options.startFrom());
    new TrainingRun(settings, trainingMatch(options, simulator),
        new SimulatedMatch(simulator, options.yardstickDeals(), options.threads()),
        InstantSource.system()).run();
  }

  /** The match a challenger plays for the lead: backed up by a longer one, if asked for. */
  private static BotTrainer.Match trainingMatch(Options options, GameSimulator simulator) {
    BotTrainer.Match quick = new SimulatedMatch(simulator, options.deals(), options.threads());
    if (options.confirmDeals().isEmpty()) return quick;
    return new ConfirmedMatch(quick,
        new SimulatedMatch(simulator, options.confirmDeals().getAsInt(), options.threads()));
  }
}
