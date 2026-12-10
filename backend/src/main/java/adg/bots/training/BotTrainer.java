package adg.bots.training;

import adg.bots.BotWeights;
import java.util.Random;

/**
 * Trains a bot's weights by letting bots play: each generation it nudges the best weights so far
 * ({@link BotWeights#mutated}) and lets the nudged ones play a match against them. The nudged
 * weights take over only when they win more of the match than they lose — so the trainer never
 * ends on weights that lost to where it started, by its own measure.
 */
public final class BotTrainer {

  /** A match between two sets of weights: how many games each won. */
  public interface Match {
    Outcome play(BotWeights challenger, BotWeights best, long seed);
  }

  /** How a match went: games won by the challenger, and by the best so far. */
  public record Outcome(int challengerWins, int bestWins) {}

  private final Match match;
  private final Random random;
  private final double strength;

  /**
   * @param random the source of the nudges and the matches' deals: seeded, a run repeats exactly
   * @param strength how far a nudge moves a weight, at most: 0.2 is a fifth of itself
   */
  public BotTrainer(Match match, Random random, double strength) {
    this.match = match;
    this.random = random;
    this.strength = strength;
  }

  /** The best weights found in {@code generations} rounds of nudging, starting from {@code start}. */
  public BotWeights train(BotWeights start, int generations) {
    BotWeights best = start;
    for (int generation = 0; generation < generations; generation++) {
      BotWeights challenger = best.mutated(random, strength);
      Outcome outcome = match.play(challenger, best, random.nextLong());
      if (outcome.challengerWins() > outcome.bestWins()) best = challenger;
    }
    return best;
  }
}
