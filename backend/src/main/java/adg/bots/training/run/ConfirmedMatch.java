package adg.bots.training.run;

import adg.bots.BotWeights;
import adg.bots.training.BotTrainer;
import java.util.SplittableRandom;

/**
 * A match whose win must be backed up: the challenger first plays a quick match, and only when it
 * wins that one does it play a longer one, which decides. Between two nearly equal bots, half the
 * quick matches are won by luck; few of those lucky winners also win the longer match. Most
 * challengers lose the quick match, so the longer one costs time only now and then.
 */
public final class ConfirmedMatch implements BotTrainer.Match {

  private final BotTrainer.Match quick;
  private final BotTrainer.Match confirmation;

  public ConfirmedMatch(BotTrainer.Match quick, BotTrainer.Match confirmation) {
    this.quick = quick;
    this.confirmation = confirmation;
  }

  /**
   * The quick match's outcome when the challenger loses it, else the longer match's. The longer
   * match gets deals of its own, drawn from {@code seed}: replaying the quick deals would repeat
   * their luck.
   */
  @Override
  public BotTrainer.Outcome play(BotWeights challenger, BotWeights best, long seed) {
    BotTrainer.Outcome first = quick.play(challenger, best, seed);
    if (first.challengerWins() <= first.bestWins()) return first;
    return confirmation.play(challenger, best, new SplittableRandom(seed).nextLong());
  }
}
