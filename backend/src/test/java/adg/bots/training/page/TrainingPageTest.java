package adg.bots.training.page;

import static org.junit.jupiter.api.Assertions.assertEquals;

import adg.bots.training.ProgressLog;
import adg.bots.training.Yardstick;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * {@link TrainingPage}: how a training run is going, drawn from the files the trainer writes as it
 * goes — so Keezen can show it at any moment, without copying the files off the Pi first.
 */
class TrainingPageTest {

  private static final Pattern TILE =
      Pattern.compile("<div class=\"value\">(.*?)</div><div class=\"label\">(.*?)</div>");

  private static final Pattern TITLE = Pattern.compile("<title>(.*?)</title>");
  private static final Pattern ROW =
      Pattern.compile("<tr><td>(.*?)</td><td>(.*?)</td><td>(.*?)</td></tr>");

  // Three generations: two challengers took over, the last after a long confirmation match, so
  // 1,200 games in all. The yardstick measured the best weights three times: even at the start,
  // 55.5% at generation 2 — the best ever, so games play with those — and 51.5% now.
  @Test
  void thePageShowsTheRunsHeadlineNumbers_fromTheTrainersFiles(@TempDir Path dir)
      throws IOException {
    writeThreeGenerations(dir);

    Map<String, String> tiles = tiles(TrainingPage.html(dir));

    assertEquals(Map.of(
        "generations", "3",
        "games played", "1,200",
        "times a challenger took over", "2",
        "games play with (generation 2)", "55.5%",
        "latest win % against hand-made", "51.5%"), tiles);
  }

  // The yardstick chart has a point for every measurement, saying how far luck alone could have
  // moved it: less, the more games it played — 200 at the start, 400 after. The same numbers are
  // in a table, for whoever can't read the chart. The takeover chart steps up at every generation
  // a challenger took over.
  @Test
  void theChartsShowEveryMeasurementWithItsLuck_andEveryTakeover(@TempDir Path dir)
      throws IOException {
    writeThreeGenerations(dir);

    String html = TrainingPage.html(dir);

    assertEquals(List.of(
        "Keezen bot training",
        "Win percentage against the hand-made weights, per generation",
        "Generation 0: won 50.0% (±6.9) against the hand-made weights",
        "Generation 2: won 55.5% (±4.9) against the hand-made weights",
        "Generation 3: won 51.5% (±4.9) against the hand-made weights",
        "Number of times a challenger took over, over the generations",
        "Generation 1: a challenger took over, 1 so far",
        "Generation 3: a challenger took over, 2 so far"), matches(TITLE, html));
    assertEquals(List.of("0 50.0% ±6.9", "2 55.5% ±4.9", "3 51.5% ±4.9"), matches(ROW, html));
  }

  private static void writeThreeGenerations(Path dir) throws IOException {
    write(dir.resolve(ProgressLog.FILE), "generation,time,challengerWins,bestWins,kept",
        "1,2026-12-10T10:00:00Z,55,45,challenger",
        "2,2026-12-10T10:02:00Z,40,60,best",
        "3,2026-12-10T10:09:00Z,510,490,challenger");
    write(dir.resolve(Yardstick.FILE), "generation,time,wins,losses",
        "0,2026-12-10T09:58:00Z,100,100",
        "2,2026-12-10T10:03:00Z,222,178",
        "3,2026-12-10T10:10:00Z,206,194");
  }

  private static void write(Path file, String header, String... lines) throws IOException {
    Files.writeString(file, header + "\n" + String.join("\n", lines) + "\n");
  }

  /** Every match of {@code pattern} in the page, its groups joined by spaces. */
  private static List<String> matches(Pattern pattern, String html) {
    List<String> found = new ArrayList<>();
    Matcher match = pattern.matcher(html);
    while (match.find()) {
      List<String> groups = new ArrayList<>();
      for (int i = 1; i <= match.groupCount(); i++) groups.add(match.group(i));
      found.add(String.join(" ", groups));
    }
    return found;
  }

  /** The page's tiles, label to value. */
  private static Map<String, String> tiles(String html) {
    Map<String, String> tiles = new LinkedHashMap<>();
    Matcher tile = TILE.matcher(html);
    while (tile.find()) tiles.put(tile.group(2), tile.group(1));
    return tiles;
  }
}
