package adg.bots.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import adg.bots.BotWeights;
import adg.bots.training.BotTrainer.Outcome;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * {@link BotTrainer}: trains weights by matches between them. Its matches here are stand-ins that
 * decide at once, so the trainer's own rule — keep only what wins — is what is tested, not bots.
 */
class BotTrainerTest {

  // The trainer keeps a nudged set of weights only when it wins its match. When every challenger
  // loses, it ends exactly where it started. When a match only rewards a higher weight for
  // progress, every weights it keeps had more of it than the ones before — it never steps back.
  @Test
  void theTrainerKeepsNudgedWeightsOnlyWhenTheyWin_soItNeverStepsBack() {
    BotTrainer.Match alwaysLost = (challenger, best, seed) -> new Outcome(0, 1);
    BotWeights unchanged = new BotTrainer(alwaysLost, new Random(1), 0.2)
        .train(BotWeights.DEFAULT, 20);
    assertEquals(BotWeights.DEFAULT, unchanged);

    List<Double> kept = new ArrayList<>();
    BotTrainer.Match moreProgressWins = (challenger, best, seed) -> {
      boolean better = challenger.progress() > best.progress();
      if (better) kept.add(challenger.progress());
      return better ? new Outcome(1, 0) : new Outcome(0, 1);
    };
    BotWeights trained = new BotTrainer(moreProgressWins, new Random(1), 0.2)
        .train(BotWeights.DEFAULT, 20);

    assertTrue(trained.progress() > BotWeights.DEFAULT.progress());
    assertEquals(kept.getLast(), trained.progress());
    for (int i = 1; i < kept.size(); i++) assertTrue(kept.get(i) > kept.get(i - 1));
  }
}
