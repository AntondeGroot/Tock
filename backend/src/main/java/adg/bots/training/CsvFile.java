package adg.bots.training;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A CSV file that a training run adds lines to. The header is written only when the file is new,
 * so a run resumed after a restart carries on in the same file. Read back by {@link #rows}.
 */
public final class CsvFile {

  private final Path file;
  private final String header;

  CsvFile(Path file, String header) {
    this.file = file;
    this.header = header;
  }

  void append(Object... values) {
    StringBuilder line = new StringBuilder();
    for (Object value : values) {
      if (!line.isEmpty()) line.append(',');
      line.append(value);
    }
    try {
      if (!Files.exists(file)) Files.writeString(file, header + "\n");
      Files.writeString(file, line + "\n", StandardOpenOption.APPEND);
    } catch (IOException e) {
      throw new UncheckedIOException("could not write " + file, e);
    }
  }

  /**
   * The lines of a CSV file, each as column name to value; none while there is no file yet. A line
   * the trainer is still writing — fewer values than the header has names — is left out.
   */
  public static List<Map<String, String>> rows(Path file) {
    if (!Files.exists(file)) return List.of();
    List<String> lines;
    try {
      lines = Files.readAllLines(file);
    } catch (IOException e) {
      throw new UncheckedIOException("could not read " + file, e);
    }
    String[] names = lines.getFirst().split(",");
    List<Map<String, String>> rows = new ArrayList<>();
    for (String line : lines.subList(1, lines.size())) {
      String[] values = line.split(",");
      if (values.length != names.length) continue;
      Map<String, String> row = new HashMap<>();
      for (int i = 0; i < names.length; i++) row.put(names[i], values[i]);
      rows.add(row);
    }
    return rows;
  }
}
