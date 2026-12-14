package adg.bots.training.run;

import adg.bots.BotWeights;
import adg.bots.training.ProgressLog;
import adg.bots.training.TrainingState;
import adg.bots.training.Yardstick;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.RecordComponent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The report a finished run writes for check.sh: how long it trained, how often a challenger took
 * over, how the trained weights did against the hand-made ones, and each weight before and after.
 * Made from the run's own files, so it covers the whole run, across restarts.
 */
final class TrainingReport {

  static final String FILE = "report.txt";

  private TrainingReport() {}

  static void write(Path dir, TrainingState end, Instant finished, Path trainedWeights) {
    List<String[]> progress = rows(dir.resolve(ProgressLog.FILE));
    List<String[]> yardstick = rows(dir.resolve(Yardstick.FILE));
    List<String> lines = new ArrayList<>();
    lines.add("Training finished at " + finished + ", after " + end.generation() + " generations.");
    lines.add("Games played: " + progress.stream()
        .mapToInt(row -> Integer.parseInt(row[2]) + Integer.parseInt(row[3])).sum());
    lines.add("Times a challenger took over: "
        + progress.stream().filter(row -> row[4].equals("challenger")).count());
    if (!yardstick.isEmpty()) {
      lines.add("Against the hand-made weights: " + winShare(yardstick.getFirst())
          + " at the start, " + winShare(yardstick.getLast())
          + " at generation " + yardstick.getLast()[0]);
    }
    lines.add("");
    lines.addAll(weightsTable(end.best()));
    lines.add("");
    lines.add("Trained weights: " + trainedWeights);
    lines.add("To let the bots play with them, copy that file to "
        + "backend/src/main/resources/bots/trained-weights.json");
    try {
      Files.write(dir.resolve(FILE), lines);
    } catch (IOException e) {
      throw new UncheckedIOException("could not write the training report", e);
    }
  }

  private static List<String> weightsTable(BotWeights trained) {
    List<String> table = new ArrayList<>();
    table.add(String.format(Locale.ROOT, "%-20s%10s%10s", "weight", "hand-made", "trained"));
    RecordComponent[] names = BotWeights.class.getRecordComponents();
    double[] before = BotWeights.DEFAULT.values();
    double[] after = trained.values();
    for (int i = 0; i < names.length; i++) {
      table.add(String.format(Locale.ROOT, "%-20s%10.3f%10.3f",
          names[i].getName(), before[i], after[i]));
    }
    return table;
  }

  private static String winShare(String[] measurement) {
    double wins = Integer.parseInt(measurement[2]);
    double games = wins + Integer.parseInt(measurement[3]);
    return String.format(Locale.ROOT, "%.1f%%", 100 * wins / games);
  }

  /** The lines of a CSV file the run wrote, split, without the header; none without the file. */
  private static List<String[]> rows(Path file) {
    try {
      if (!Files.exists(file)) return List.of();
      return Files.readAllLines(file).stream().skip(1).map(line -> line.split(",")).toList();
    } catch (IOException e) {
      throw new UncheckedIOException("could not read " + file, e);
    }
  }
}
