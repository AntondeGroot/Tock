package adg.bots.training.run;

import static org.junit.jupiter.api.Assertions.assertEquals;

import adg.bots.BotWeights;
import adg.bots.training.BotTrainer.Match;
import adg.bots.training.BotTrainer.Outcome;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * {@link ConfirmedMatch}: a quick match, and for a challenger that wins it, a longer one that must
 * back the win up. Its matches here are stand-ins with a fixed outcome, which note that they were
 * played.
 */
class ConfirmedMatchTest {

  private final List<String> played = new ArrayList<>();
  private final BotWeights challenger = BotWeights.DEFAULT.mutated(new Random(1), 0.2);

  // Two nearly equal bots split 100 games about evenly, so half the challengers win their quick
  // match by luck alone. A challenger that loses it is out at once: the long match is not played.
  // One that wins it plays the long match, and that decides: a quick win it does not back up was
  // luck, so the trainer is told about the long match only.
  @Test
  void aQuickWinCountsOnlyWhenTheLongerMatchBacksItUp() {
    Outcome quickLoss = new Outcome(45, 55);
    Outcome quickWin = new Outcome(55, 45);
    Outcome longLoss = new Outcome(190, 210);
    Outcome longWin = new Outcome(220, 180);

    assertEquals(quickLoss, confirmed(quickLoss, longWin));
    assertEquals(List.of("quick"), played);

    played.clear();
    assertEquals(longLoss, confirmed(quickWin, longLoss));
    assertEquals(longWin, confirmed(quickWin, longWin));
    assertEquals(List.of("quick", "long", "quick", "long"), played);
  }

  private Outcome confirmed(Outcome quick, Outcome confirmation) {
    return new ConfirmedMatch(standIn("quick", quick), standIn("long", confirmation))
        .play(challenger, BotWeights.DEFAULT, 7);
  }

  private Match standIn(String name, Outcome outcome) {
    return (challenger, best, seed) -> {
      played.add(name);
      return outcome;
    };
  }
}
