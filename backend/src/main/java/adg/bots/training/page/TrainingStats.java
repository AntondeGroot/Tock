package adg.bots.training.page;

import adg.bots.training.CsvFile;
import adg.bots.training.ProgressLog;
import adg.bots.training.Yardstick;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * How a training run is going, read from the files its trainer writes: {@link ProgressLog#FILE}
 * and {@link Yardstick#FILE}.
 *
 * @param generations how many generations have been played
 * @param games how many games they took, confirmation matches included
 * @param takeovers the generations in which a challenger became the best, in order
 * @param yardstick every measurement of the best weights against the hand-made ones, in order
 */
record TrainingStats(
    int generations, long games, List<Integer> takeovers, List<Measurement> yardstick) {

  /** Above this share the yardstick's weights play better than the hand-made ones. */
  private static final double EVEN = 50;

  /** 1.96 standard errors: luck alone stays within this, 95 times out of 100. */
  private static final double LUCK_95 = 1.96;

  /**
   * One yardstick measurement.
   *
   * @param percent the share of games the best weights won against the hand-made ones
   * @param luck how far luck alone could have moved that share, either way, in percent points
   */
  record Measurement(int generation, double percent, double luck) {}

  static TrainingStats read(Path dir) {
    List<Map<String, String>> progress = CsvFile.rows(dir.resolve(ProgressLog.FILE));
    long games = 0;
    List<Integer> takeovers = new ArrayList<>();
    for (Map<String, String> row : progress) {
      games += Long.parseLong(row.get("challengerWins")) + Long.parseLong(row.get("bestWins"));
      if ("challenger".equals(row.get("kept"))) {
        takeovers.add(Integer.parseInt(row.get("generation")));
      }
    }
    List<Measurement> yardstick = new ArrayList<>();
    for (Map<String, String> row : CsvFile.rows(dir.resolve(Yardstick.FILE))) {
      measurement(row).ifPresent(yardstick::add);
    }
    return new TrainingStats(
        progress.size(), games, List.copyOf(takeovers), List.copyOf(yardstick));
  }

  /**
   * The measurement whose weights games play with: the first with the highest share, above even —
   * the yardstick publishes only weights that measure better than ever before.
   */
  Optional<Measurement> playing() {
    Measurement best = null;
    for (Measurement m : yardstick) {
      if (m.percent() > EVEN && (best == null || m.percent() > best.percent())) best = m;
    }
    return Optional.ofNullable(best);
  }

  Optional<Measurement> latest() {
    return yardstick.isEmpty() ? Optional.empty() : Optional.of(yardstick.getLast());
  }

  private static Optional<Measurement> measurement(Map<String, String> row) {
    long wins = Long.parseLong(row.get("wins"));
    long games = wins + Long.parseLong(row.get("losses"));
    if (games == 0) return Optional.empty();
    double share = (double) wins / games;
    double luck = LUCK_95 * Math.sqrt(share * (1 - share) / games);
    return Optional.of(
        new Measurement(Integer.parseInt(row.get("generation")), 100 * share, 100 * luck));
  }
}
