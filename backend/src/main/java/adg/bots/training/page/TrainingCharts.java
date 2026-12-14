package adg.bots.training.page;

import static adg.bots.training.page.ChartFrame.format;

import adg.bots.training.page.TrainingStats.Measurement;
import java.util.List;

/** The training page's two charts: the yardstick, and the takeovers counted up. */
final class TrainingCharts {

  /** The yardstick chart shows at least 40% to 60%, so a flat run doesn't look like a wild one. */
  private static final double LEAST_LOW = 40;
  private static final double LEAST_HIGH = 60;
  private static final double EVEN = 50;
  /** The yardstick's scale is rounded out to whole steps of this many percent. */
  private static final double ROUND_TO = 5;

  private TrainingCharts() {}

  /** Win % against the hand-made weights, with the band that luck alone could explain. */
  static String yardstick(List<Measurement> points) {
    double lo = LEAST_LOW;
    double hi = LEAST_HIGH;
    for (Measurement m : points) {
      lo = Math.min(lo, m.percent() - m.luck());
      hi = Math.max(hi, m.percent() + m.luck());
    }
    ChartFrame frame = new ChartFrame(points.getFirst().generation(), points.getLast().generation(),
        Math.floor(lo / ROUND_TO) * ROUND_TO, Math.ceil(hi / ROUND_TO) * ROUND_TO);

    StringBuilder band = new StringBuilder();
    for (Measurement m : points) band.append(point(frame, m.generation(), m.percent() + m.luck()));
    for (Measurement m : points.reversed()) {
      band.append(point(frame, m.generation(), m.percent() - m.luck()));
    }
    StringBuilder line = new StringBuilder();
    StringBuilder marks = new StringBuilder();
    for (Measurement m : points) {
      line.append(point(frame, m.generation(), m.percent()));
      marks.append(mark(frame, m.generation(), m.percent(), format(
          "Generation %,d: won %.1f%% (±%.1f) against the hand-made weights",
          m.generation(), m.percent(), m.luck())));
    }
    String even = format(
        "<line class=\"even\" x1=\"%d\" x2=\"%d\" y1=\"%.1f\" y2=\"%.1f\"/>"
            + "<text class=\"tick\" x=\"%d\" y=\"%.1f\" text-anchor=\"end\">"
            + "50%%: no better than hand-made</text>",
        ChartFrame.LEFT, ChartFrame.WIDTH - ChartFrame.RIGHT, frame.y(EVEN), frame.y(EVEN),
        ChartFrame.WIDTH - ChartFrame.RIGHT, frame.y(EVEN) + 16);
    return ChartFrame.svg("Win percentage against the hand-made weights, per generation",
        frame.axes(t -> format("%.0f%%", t), ROUND_TO, "generation")
            + "<polygon class=\"band\" points=\"" + band.toString().trim() + "\"/>" + even
            + "<polyline class=\"line\" points=\"" + line.toString().trim() + "\"/>" + marks);
  }

  /** How many times a challenger beat the best so far, counted up over the generations. */
  static String takeovers(List<Integer> takeovers, int lastGeneration) {
    ChartFrame frame = new ChartFrame(0, lastGeneration, 0, Math.max(takeovers.size(), 1));
    StringBuilder path = new StringBuilder(format("M%.1f,%.1f", frame.x(0), frame.y(0)));
    StringBuilder marks = new StringBuilder();
    for (int n = 1; n <= takeovers.size(); n++) {
      int generation = takeovers.get(n - 1);
      path.append(format(" H%.1f V%.1f", frame.x(generation), frame.y(n)));
      marks.append(mark(frame, generation, n,
          format("Generation %,d: a challenger took over, %,d so far", generation, n)));
    }
    path.append(format(" H%.1f", frame.x(lastGeneration)));
    return ChartFrame.svg("Number of times a challenger took over, over the generations",
        frame.axes(t -> format("%.0f", t), 1, "generation")
            + "<path class=\"line\" d=\"" + path + "\"/>" + marks);
  }

  private static String point(ChartFrame frame, double x, double y) {
    return format("%.1f,%.1f ", frame.x(x), frame.y(y));
  }

  /** A dot, with what it means on hover — over a larger circle that is easier to hit. */
  private static String mark(ChartFrame frame, double x, double y, String title) {
    return format("<g class=\"hit\"><circle cx=\"%.1f\" cy=\"%.1f\" r=\"12\" fill=\"transparent\"/>"
            + "<circle class=\"dot\" cx=\"%.1f\" cy=\"%.1f\" r=\"4\"/><title>%s</title></g>",
        frame.x(x), frame.y(y), frame.x(x), frame.y(y), title);
  }
}
