package adg.bots.training;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * A CSV file that a training run adds lines to. The header is written only when the file is new,
 * so a run resumed after a restart carries on in the same file.
 */
final class CsvFile {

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
}
