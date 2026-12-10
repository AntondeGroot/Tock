package adg.bots.training;

import adg.bots.BotWeights;
import adg.bots.training.BotTrainer.Generation;
import adg.bots.training.BotTrainer.Outcome;
import java.nio.file.Path;
import java.time.InstantSource;
import java.util.function.Consumer;

/**
 * Measures, every few generations, how the best weights so far do against the hand-made
 * {@link BotWeights#DEFAULT}, and writes it to a CSV file for graph.py.
 *
 * <p>The trainer's own matches only say that new weights beat the ones just before them: not
 * whether they play better than where training began. This match is always against the same
 * weights, on the same deals, so its results can be compared with each other over the whole run.
 */
public final class Yardstick implements Consumer<Generation> {

  /** The file's name in a run's folder. */
  public static final String FILE = "yardstick.csv";

  private final BotTrainer.Match match;
  private final int every;
  private final long deals;
  private final CsvFile csv;
  private final InstantSource clock;

  /**
   * @param every measure after each generation whose number is a multiple of this
   * @param deals the seed of the deals, the same for every measurement
   */
  public Yardstick(BotTrainer.Match match, int every, long deals, Path file, InstantSource clock) {
    this.match = match;
    this.every = every;
    this.deals = deals;
    this.csv = new CsvFile(file, "generation,time,wins,losses");
    this.clock = clock;
  }

  @Override
  public void accept(Generation generation) {
    if (generation.state().generation() % every == 0) measure(generation.state());
  }

  /** Measures {@code state}'s best weights now, whatever its generation. */
  public void measure(TrainingState state) {
    Outcome outcome = match.play(state.best(), BotWeights.DEFAULT, deals);
    csv.append(state.generation(), clock.instant(), outcome.challengerWins(), outcome.bestWins());
  }
}
