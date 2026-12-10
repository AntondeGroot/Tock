package adg.bots;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

/** {@link BotWeights}: what a bot values in a position, and how training nudges it. */
class BotWeightsTest {

  // Training tries weights nudged a little from the best so far. A nudge of 20% moves each weight
  // by at most a fifth of itself — never across zero, so a weight never turns from good to bad —
  // and it does move them. The same seed nudges alike, so a training run can be repeated; another
  // seed nudges otherwise.
  @Test
  void aNudge_movesEachWeightByAtMostItsShare_andTheSameSeedNudgesAlike() {
    BotWeights nudged = BotWeights.DEFAULT.mutated(new Random(7), 0.2);

    double[] before = BotWeights.DEFAULT.values();
    double[] after = nudged.values();
    for (int i = 0; i < before.length; i++) {
      double moved = Math.abs(after[i] - before[i]);
      assertTrue(moved <= 0.2 * Math.abs(before[i]) + 1e-12, "weight " + i + " moved " + moved);
      assertTrue(Math.signum(after[i]) == Math.signum(before[i]), "weight " + i + " kept its sign");
    }
    assertNotEquals(BotWeights.DEFAULT, nudged);
    assertEquals(nudged, BotWeights.DEFAULT.mutated(new Random(7), 0.2));
    assertNotEquals(nudged, BotWeights.DEFAULT.mutated(new Random(8), 0.2));
  }
}
