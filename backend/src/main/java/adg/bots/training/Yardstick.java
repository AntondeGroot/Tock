package adg.bots.training;

import adg.bots.BotWeights;
import adg.bots.TrainedWeights;
import adg.bots.training.BotTrainer.Generation;
import adg.bots.training.BotTrainer.Outcome;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.InstantSource;
import java.util.function.Consumer;

/**
 * Measures, every few generations, how the best weights so far do against the hand-made
 * {@link BotWeights#DEFAULT}, and writes it to a CSV file for graph.py.
 *
 * <p>The trainer's own matches only say that new weights beat the ones just before them: not
 * whether they play better than where training began. This match is always against the same
 * weights, on the same deals, so its results can be compared with each other over the whole run.
 *
 * <p>Weights that beat the hand-made ones, and measure better than any before them in the run,
 * are published for games: the game server on the Pi plays with them while training goes on.
 */
public final class Yardstick implements Consumer<Generation> {

  /** The file's name in a run's folder. */
  public static final String FILE = "yardstick.csv";

  /** The share of the games that only weights better than the hand-made ones win. */
  private static final double EVEN = 0.5;

  private final BotTrainer.Match match;
  private final int every;
  private final long deals;
  private final Path file;
  private final CsvFile csv;
  private final Path playWeights;
  private final InstantSource clock;
  private double bestShare;

  /**
   * @param every measure after each generation whose number is a multiple of this
   * @param deals the seed of the deals, the same for every measurement
   * @param playWeights where weights for games are published
   */
  public Yardstick(BotTrainer.Match match, int every, long deals, Path file, Path playWeights,
      InstantSource clock) {
    this.match = match;
    this.every = every;
    this.deals = deals;
    this.file = file;
    this.csv = new CsvFile(file, "generation,time,wins,losses");
    this.playWeights = playWeights;
    this.clock = clock;
    this.bestShare = Math.max(EVEN, bestShareSoFar());
  }

  @Override
  public void accept(Generation generation) {
    if (generation.state().generation() % every == 0) measure(generation.state());
  }

  /** Measures {@code state}'s best weights now, whatever its generation. */
  public void measure(TrainingState state) {
    Outcome outcome = match.play(state.best(), BotWeights.DEFAULT, deals);
    csv.append(state.generation(), clock.instant(), outcome.challengerWins(), outcome.bestWins());
    double share = share(outcome.challengerWins(), outcome.bestWins());
    if (share > bestShare) {
      bestShare = share;
      publish(state.best());
    }
  }

  /**
   * Writes the weights next to the file first, then moves them in place in one step: the game
   * server may read the file at any moment, and must never find it half written.
   */
  private void publish(BotWeights weights) {
    Path next = playWeights.resolveSibling(playWeights.getFileName() + ".next");
    TrainedWeights.save(weights, next);
    try {
      Files.move(next, playWeights,
          StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    } catch (IOException e) {
      throw new UncheckedIOException("could not publish the weights for games", e);
    }
  }

  /** The highest share of wins measured earlier in this run: before a restart, say. */
  private double bestShareSoFar() {
    if (!Files.exists(file)) return 0;
    try {
      return Files.readAllLines(file).stream().skip(1).map(line -> line.split(","))
          .mapToDouble(row -> share(Integer.parseInt(row[2]), Integer.parseInt(row[3])))
          .max().orElse(0);
    } catch (IOException e) {
      throw new UncheckedIOException("could not read " + file, e);
    }
  }

  private static double share(int wins, int losses) {
    return wins + losses == 0 ? 0 : (double) wins / (wins + losses);
  }
}
