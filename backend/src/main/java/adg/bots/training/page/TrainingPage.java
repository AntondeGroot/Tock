package adg.bots.training.page;

import static adg.bots.training.page.ChartFrame.format;

import adg.bots.training.page.TrainingStats.Measurement;
import java.nio.file.Path;
import java.util.List;

/**
 * A training run's progress as one HTML page, drawn from the files its trainer writes as it goes:
 * what Keezen shows at /preview/training, so the run can be followed without copying them off the
 * Pi first.
 */
public final class TrainingPage {

  private static final String STYLE = """
      :root { --surface:#fff; --text:#191919; --muted:#666; --series:#257de0; --grid:#e6e6e6; }
      @media (prefers-color-scheme: dark) {
        :root { --surface:#191919; --text:#efefef; --muted:#9c9c9c; --series:#338ced; --grid:#333; } }
      body { background:var(--surface); color:var(--text); font:15px system-ui, sans-serif;
             max-width:800px; margin:32px auto; padding:0 16px; }
      h1 { font-size:22px; } h2 { font-size:17px; margin:32px 0 4px; }
      p.note { color:var(--muted); margin:0 0 8px; }
      .tiles { display:flex; gap:24px; flex-wrap:wrap; }
      .value { font-size:28px; font-weight:600; } .label { color:var(--muted); }
      svg { width:100%; height:auto; }
      .grid { stroke:var(--grid); } .axis { stroke:var(--muted); }
      .tick { fill:var(--muted); font-size:12px; }
      .even { stroke:var(--muted); stroke-dasharray:4 4; }
      .line { fill:none; stroke:var(--series); stroke-width:2; }
      .band { fill:var(--series); opacity:.15; }
      .dot { fill:var(--series); stroke:var(--surface); stroke-width:2; }
      .hit:hover .dot { r:6; }
      table { border-collapse:collapse; } td, th { padding:2px 12px; text-align:right; }
      """;

  private static final String YARDSTICK_NOTE = "The best weights so far play the hand-made ones on"
      + " the same deals every time. Above 50% they play better. The shaded band is how far luck"
      + " alone could move each point (95%).";
  private static final String TAKEOVER_NOTE = "Each generation a nudged copy plays the best so"
      + " far; when it wins, and backs that up in a longer match, it becomes the best. A curve that"
      + " flattens means the nudges rarely find anything better any more.";

  private TrainingPage() {}

  /** The page for the run whose files are in {@code dir}. */
  public static String html(Path dir) {
    TrainingStats stats = TrainingStats.read(dir);
    if (stats.generations() == 0 && stats.yardstick().isEmpty()) return noRun();
    return page("<div class=\"tiles\">" + tiles(stats) + "</div>\n"
        + "<h2>Win % against the hand-made weights</h2>\n"
        + "<p class=\"note\">" + YARDSTICK_NOTE + "</p>\n"
        + yardstick(stats.yardstick()) + "\n"
        + "<h2>Times a challenger took over</h2>\n"
        + "<p class=\"note\">" + TAKEOVER_NOTE + "</p>\n"
        + takeovers(stats));
  }

  /** The page where no run has written anything: no folder to read, or none of its files yet. */
  public static String noRun() {
    return page("<p>No training run here yet. On the Pi, one is started with"
        + " <code>bot-training/start.sh</code>.</p>");
  }

  private static String page(String body) {
    return "<!DOCTYPE html>\n"
        + "<html lang=\"en\"><head><meta charset=\"utf-8\"><title>Keezen bot training</title>\n"
        + "<style>" + STYLE + "</style></head><body>\n"
        + "<h1>Keezen bot training</h1>\n"
        + body
        + "\n</body></html>\n";
  }

  /** The takeover chart, once a generation has been played. */
  private static String takeovers(TrainingStats stats) {
    if (stats.generations() == 0) return "<p>No generation played yet.</p>";
    return TrainingCharts.takeovers(stats.takeovers(), stats.generations());
  }

  /** The yardstick chart, and the same numbers as a table. */
  private static String yardstick(List<Measurement> points) {
    if (points.isEmpty()) return "<p>No yardstick measured yet.</p>";
    StringBuilder rows = new StringBuilder();
    for (Measurement m : points) {
      rows.append(format("<tr><td>%,d</td><td>%.1f%%</td><td>±%.1f</td></tr>",
          m.generation(), m.percent(), m.luck()));
    }
    return TrainingCharts.yardstick(points)
        + "<details><summary>As a table</summary><table><tr><th>generation</th><th>win %</th>"
        + "<th>luck</th></tr>" + rows + "</table></details>";
  }

  private static String tiles(TrainingStats stats) {
    StringBuilder tiles = new StringBuilder()
        .append(tile("generations", format("%,d", stats.generations())))
        .append(tile("games played", format("%,d", stats.games())))
        .append(tile("times a challenger took over", format("%,d", stats.takeovers().size())));
    stats.playing().ifPresent(m -> tiles.append(tile(
        format("games play with (generation %,d)", m.generation()), percent(m.percent()))));
    stats.latest().ifPresent(m ->
        tiles.append(tile("latest win % against hand-made", percent(m.percent()))));
    return tiles.toString();
  }

  private static String tile(String label, String value) {
    return "<div class=\"tile\"><div class=\"value\">" + value + "</div><div class=\"label\">"
        + label + "</div></div>";
  }

  private static String percent(double value) {
    return format("%.1f%%", value);
  }
}
