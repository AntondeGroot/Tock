package adg.bots.training.page;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.DoubleFunction;

/**
 * The frame of a chart on the training page: its size, how values map onto it, and its axes. Drawn
 * as SVG, styled by the page's classes (grid, axis, tick).
 */
final class ChartFrame {

  static final int WIDTH = 760;
  static final int HEIGHT = 280;
  static final int LEFT = 56;
  static final int RIGHT = 20;
  static final int TOP = 16;
  static final int BOTTOM = 40;

  /** How many steps an axis is divided into, about. */
  private static final int TICKS = 5;

  private final double xLo;
  private final double xHi;
  private final double yLo;
  private final double yHi;

  /** A frame from {@code xLo} to {@code xHi} across and {@code yLo} to {@code yHi} up. */
  ChartFrame(double xLo, double xHi, double yLo, double yHi) {
    this.xLo = xLo;
    this.xHi = xHi == xLo ? xLo + 1 : xHi;
    this.yLo = yLo;
    this.yHi = yHi == yLo ? yLo + 1 : yHi;
  }

  /** Where {@code value} lies across, in the SVG's units. */
  double x(double value) {
    return LEFT + (value - xLo) * (WIDTH - RIGHT - LEFT) / (xHi - xLo);
  }

  /** Where {@code value} lies up, in the SVG's units: higher values nearer the top. */
  double y(double value) {
    return HEIGHT - BOTTOM + (value - yLo) * (TOP - (HEIGHT - BOTTOM)) / (yHi - yLo);
  }

  /**
   * Grid lines with their values up the side, generations along the bottom.
   *
   * @param yStep the smallest step up the side: 1 for a count, which has no halves
   */
  String axes(DoubleFunction<String> yFormat, double yStep, String xLabel) {
    StringBuilder axes = new StringBuilder();
    for (double t : ticks(yLo, yHi, yStep)) {
      axes.append(format("<line class=\"grid\" x1=\"%d\" x2=\"%d\" y1=\"%.1f\" y2=\"%.1f\"/>",
              LEFT, WIDTH - RIGHT, y(t), y(t)))
          .append(format("<text class=\"tick\" x=\"%d\" y=\"%.1f\" text-anchor=\"end\">%s</text>",
              LEFT - 8, y(t) + 4, yFormat.apply(t)));
    }
    for (double t : ticks(xLo, xHi, 1)) {
      axes.append(format("<text class=\"tick\" x=\"%.1f\" y=\"%d\" text-anchor=\"middle\">%,d</text>",
          x(t), HEIGHT - BOTTOM + 18, (long) t));
    }
    return axes.append(format("<line class=\"axis\" x1=\"%d\" x2=\"%d\" y1=\"%d\" y2=\"%d\"/>",
            LEFT, WIDTH - RIGHT, HEIGHT - BOTTOM, HEIGHT - BOTTOM))
        .append(format("<text class=\"tick\" x=\"%d\" y=\"%d\" text-anchor=\"middle\">%s</text>",
            (LEFT + WIDTH - RIGHT) / 2, HEIGHT - 4, xLabel))
        .toString();
  }

  /** The chart as an SVG image, named {@code label} for screen readers and on hover. */
  static String svg(String label, String body) {
    return format("<svg viewBox=\"0 0 %d %d\" role=\"img\"><title>%s</title>%s</svg>",
        WIDTH, HEIGHT, label, body);
  }

  /** Numbers as the page writes them, whatever the server's language: 1,200 and 55.5. */
  static String format(String pattern, Object... values) {
    return String.format(Locale.ENGLISH, pattern, values);
  }

  /**
   * Round values from {@code lo} to {@code hi}, about {@link #TICKS} steps of 1, 2 or 5 (times a
   * power of ten) apart, and never less than {@code minStep}.
   */
  static List<Double> ticks(double lo, double hi, double minStep) {
    double rough = Math.max((hi - lo) / TICKS, minStep);
    double magnitude = Math.pow(10, Math.floor(Math.log10(rough)));
    double step = magnitude * 10;
    for (int m : new int[] {1, 2, 5}) {
      if (m * magnitude >= rough) {
        step = m * magnitude;
        break;
      }
    }
    List<Double> ticks = new ArrayList<>();
    for (double t = Math.ceil(lo / step) * step; t <= hi + step / 1000; t += step) ticks.add(t);
    return ticks;
  }
}
