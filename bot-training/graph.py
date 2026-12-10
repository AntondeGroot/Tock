"""Draws a training run's progress as one HTML page, from the files check.sh copied.

    python3 graph.py <folder with progress.csv and yardstick.csv>

Writes <folder>/training.html. Only the standard library, so it runs on any Mac.

progress.csv   generation,time,challengerWins,bestWins,kept   one line per generation
yardstick.csv  generation,time,wins,losses                    the best weights against the
               hand-made ones, on the same deals every time: the line that shows improvement
"""
import csv
import html
import math
import sys
from pathlib import Path

WIDTH, HEIGHT = 760, 280
LEFT, RIGHT, TOP, BOTTOM = 56, 20, 16, 40


def read(path):
    if not path.exists():
        return []
    with path.open() as f:
        return list(csv.DictReader(f))


def scale(lo, hi, out_lo, out_hi):
    span = (hi - lo) or 1
    return lambda v: out_lo + (v - lo) * (out_hi - out_lo) / span


def ticks(lo, hi, count=5):
    step = (hi - lo) / count or 1
    magnitude = 10 ** math.floor(math.log10(step))
    step = next(m * magnitude for m in (1, 2, 5, 10) if m * magnitude >= step)
    first = math.ceil(lo / step) * step
    return [first + i * step for i in range(int((hi - first) / step) + 1)]


def axes(x, y, x_ticks, y_ticks, y_format, x_label):
    parts = []
    for t in y_ticks:
        parts.append(f'<line class="grid" x1="{LEFT}" x2="{WIDTH - RIGHT}" y1="{y(t):.1f}" y2="{y(t):.1f}"/>'
                     f'<text class="tick" x="{LEFT - 8}" y="{y(t) + 4:.1f}" text-anchor="end">{y_format(t)}</text>')
    for t in x_ticks:
        parts.append(f'<text class="tick" x="{x(t):.1f}" y="{HEIGHT - BOTTOM + 18}" text-anchor="middle">{int(t):,}</text>')
    parts.append(f'<line class="axis" x1="{LEFT}" x2="{WIDTH - RIGHT}" y1="{HEIGHT - BOTTOM}" y2="{HEIGHT - BOTTOM}"/>'
                 f'<text class="tick" x="{(LEFT + WIDTH - RIGHT) / 2}" y="{HEIGHT - 4}" text-anchor="middle">{x_label}</text>')
    return "".join(parts)


def svg(body, label):
    return f'<svg viewBox="0 0 {WIDTH} {HEIGHT}" role="img" aria-label="{html.escape(label)}">{body}</svg>'


def yardstick_chart(points):
    """Win % against the hand-made weights, with the 95% band that is luck, not skill."""
    gens = [p[0] for p in points]
    pcts = [p[1] for p in points]
    margins = [p[2] for p in points]
    lo = min([40.0] + [p - m for p, m in zip(pcts, margins)])
    hi = max([60.0] + [p + m for p, m in zip(pcts, margins)])
    lo, hi = math.floor(lo / 5) * 5, math.ceil(hi / 5) * 5
    x = scale(min(gens), max(gens) if len(gens) > 1 else min(gens) + 1, LEFT, WIDTH - RIGHT)
    y = scale(lo, hi, HEIGHT - BOTTOM, TOP)

    band = [f"{x(g):.1f},{y(p + m):.1f}" for g, p, m in points] + \
           [f"{x(g):.1f},{y(p - m):.1f}" for g, p, m in reversed(points)]
    line = " ".join(f"{x(g):.1f},{y(p):.1f}" for g, p, _ in points)
    marks = "".join(
        f'<g class="hit"><circle cx="{x(g):.1f}" cy="{y(p):.1f}" r="12" fill="transparent"/>'
        f'<circle class="dot" cx="{x(g):.1f}" cy="{y(p):.1f}" r="4"/>'
        f'<title>Generation {g:,}: wins {p:.1f}% (±{m:.1f}) against the hand-made weights</title></g>'
        for g, p, m in points)
    even = (f'<line class="even" x1="{LEFT}" x2="{WIDTH - RIGHT}" y1="{y(50):.1f}" y2="{y(50):.1f}"/>'
            f'<text class="tick" x="{WIDTH - RIGHT}" y="{y(50) - 6:.1f}" text-anchor="end">50%: no better than hand-made</text>')
    body = (axes(x, y, ticks(min(gens), max(gens)), ticks(lo, hi), lambda t: f"{t:.0f}%", "generation")
            + f'<polygon class="band" points="{" ".join(band)}"/>' + even
            + f'<polyline class="line" points="{line}"/>' + marks)
    return svg(body, "Win percentage against the hand-made weights, per generation")


def takeover_chart(progress):
    """How many times a challenger beat the best so far, counted up over the generations."""
    total, steps = 0, [(0, 0)]
    for row in progress:
        if row["kept"] == "challenger":
            total += 1
            steps.append((int(row["generation"]), total))
    last = int(progress[-1]["generation"])
    steps.append((last, total))
    x = scale(0, last or 1, LEFT, WIDTH - RIGHT)
    y = scale(0, max(total, 1), HEIGHT - BOTTOM, TOP)
    path = f"M{x(0):.1f},{y(0):.1f}"
    for g, n in steps[1:]:
        path += f" H{x(g):.1f} V{y(n):.1f}"
    body = (axes(x, y, ticks(0, last), ticks(0, max(total, 1)), lambda t: f"{t:.0f}", "generation")
            + f'<path class="line" d="{path}"/>')
    return svg(body, "Number of times a challenger took over, over the generations")


def playing(points):
    """The measurement whose weights games play with: the first highest share above 50%."""
    best = None
    for generation, pct, _ in points:
        if pct > 50 and (best is None or pct > best[1]):
            best = (generation, pct)
    return best


def tile(label, value):
    return f'<div class="tile"><div class="value">{value}</div><div class="label">{label}</div></div>'


def page(folder):
    progress = read(folder / "progress.csv")
    yardstick = read(folder / "yardstick.csv")
    games = sum(int(r["challengerWins"]) + int(r["bestWins"]) for r in progress)
    takeovers = sum(r["kept"] == "challenger" for r in progress)

    points = []
    for r in yardstick:
        wins, losses = int(r["wins"]), int(r["losses"])
        n = wins + losses
        if n:
            p = wins / n
            points.append((int(r["generation"]), 100 * p, 196 * math.sqrt(p * (1 - p) / n)))

    tiles = tile("generations", f"{len(progress):,}") + tile("games played", f"{games:,}") \
        + tile("times a challenger took over", f"{takeovers:,}")
    published = playing(points)
    if published:
        tiles += tile(f"games play with (generation {published[0]:,})", f"{published[1]:.1f}%")
    if points:
        tiles += tile("latest win % against hand-made", f"{points[-1][1]:.1f}%")

    first = yardstick_chart(points) if points else "<p>No yardstick measured yet.</p>"
    rows = "".join(f"<tr><td>{g:,}</td><td>{p:.1f}%</td><td>±{m:.1f}</td></tr>" for g, p, m in points)
    second = takeover_chart(progress) if progress else ""
    return f"""<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8"><title>Keezen bot training</title>
<style>
  :root {{ --surface:#fff; --text:#191919; --muted:#666; --series:#257de0; --grid:#e6e6e6; }}
  @media (prefers-color-scheme: dark) {{
    :root {{ --surface:#191919; --text:#efefef; --muted:#9c9c9c; --series:#338ced; --grid:#333; }} }}
  body {{ background:var(--surface); color:var(--text); font:15px system-ui, sans-serif;
          max-width:800px; margin:32px auto; padding:0 16px; }}
  h1 {{ font-size:22px; }} h2 {{ font-size:17px; margin:32px 0 4px; }}
  p.note {{ color:var(--muted); margin:0 0 8px; }}
  .tiles {{ display:flex; gap:24px; flex-wrap:wrap; }}
  .value {{ font-size:28px; font-weight:600; }} .label {{ color:var(--muted); }}
  svg {{ width:100%; height:auto; }}
  .grid {{ stroke:var(--grid); }} .axis {{ stroke:var(--muted); }}
  .tick {{ fill:var(--muted); font-size:12px; }}
  .even {{ stroke:var(--muted); stroke-dasharray:4 4; }}
  .line {{ fill:none; stroke:var(--series); stroke-width:2; }}
  .band {{ fill:var(--series); opacity:.15; }}
  .dot {{ fill:var(--series); stroke:var(--surface); stroke-width:2; }}
  .hit:hover .dot {{ r:6; }}
  table {{ border-collapse:collapse; }} td, th {{ padding:2px 12px; text-align:right; }}
</style></head><body>
<h1>Keezen bot training</h1>
<div class="tiles">{tiles}</div>
<h2>Win % against the hand-made weights</h2>
<p class="note">The best weights so far play the hand-made ones on the same deals every time. Above 50% they
play better. The shaded band is how far luck alone could move each point (95%).</p>
{first}
<details><summary>As a table</summary><table><tr><th>generation</th><th>win %</th><th>luck</th></tr>{rows}</table></details>
<h2>Times a challenger took over</h2>
<p class="note">Each generation a nudged copy plays the best so far; when it wins, it becomes the best.
A curve that flattens means the nudges rarely find anything better any more.</p>
{second}
</body></html>
"""


def playing_line(folder):
    points = [(int(r["generation"]), 100 * int(r["wins"]) / (int(r["wins"]) + int(r["losses"])), 0)
              for r in read(folder / "yardstick.csv") if int(r["wins"]) + int(r["losses"])]
    published = playing(points)
    if not published:
        return "🎲 Games play with the built-in weights: nothing has beaten the hand-made ones yet."
    return (f"🎲 Games play with the weights from generation {published[0]:,}, "
            f"which won {published[1]:.1f}% against the hand-made ones.")


if __name__ == "__main__":
    folder = Path(sys.argv[1])
    (folder / "training.html").write_text(page(folder))
    print(playing_line(folder))
