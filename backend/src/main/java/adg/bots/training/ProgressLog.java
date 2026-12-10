package adg.bots.training;

import adg.bots.training.BotTrainer.Generation;
import java.nio.file.Path;
import java.time.InstantSource;
import java.util.function.Consumer;

/**
 * Writes a line per generation to a CSV file: when it finished, how its match went, and which
 * weights went on. A resumed run adds to the same file, so it holds the whole run. check.sh shows
 * the last lines, and graph.py counts how often a challenger took over.
 */
public final class ProgressLog implements Consumer<Generation> {

  /** The file's name in a run's folder. */
  public static final String FILE = "progress.csv";

  private final CsvFile csv;
  private final InstantSource clock;

  public ProgressLog(Path file, InstantSource clock) {
    this.csv = new CsvFile(file, "generation,time,challengerWins,bestWins,kept");
    this.clock = clock;
  }

  @Override
  public void accept(Generation generation) {
    csv.append(
        generation.state().generation(),
        clock.instant(),
        generation.outcome().challengerWins(),
        generation.outcome().bestWins(),
        generation.challengerKept() ? "challenger" : "best");
  }
}
