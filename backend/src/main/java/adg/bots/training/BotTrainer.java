package adg.bots.training;

import adg.bots.BotWeights;
import java.time.InstantSource;
import java.util.Random;
import java.util.SplittableRandom;
import java.util.function.Consumer;

/**
 * Trains a bot's weights by letting bots play: each generation it nudges the best weights so far
 * ({@link BotWeights#mutated}) and lets the nudged ones play a match against them. The nudged
 * weights take over only when they win more of the match than they lose — so the trainer never
 * ends on weights that lost to where it started, by its own measure.
 *
 * <p>A run can stop and carry on: each generation draws its chances — the nudge, the deals — from
 * the run's seed and its own number alone, so a run resumed from its saved {@link TrainingState}
 * goes on exactly as it would have without stopping.
 */
public final class BotTrainer {

  /** A match between two sets of weights: how many games each won. */
  public interface Match {
    Outcome play(BotWeights challenger, BotWeights best, long seed);
  }

  /** How a match went: games won by the challenger, and by the best so far. */
  public record Outcome(int challengerWins, int bestWins) {}

  /** A generation played: the state after it, its match, and whether the challenger took over. */
  public record Generation(TrainingState state, Outcome outcome, boolean challengerKept) {}

  private final Match match;
  private final long runSeed;
  private final double strength;
  private final InstantSource clock;

  /**
   * @param runSeed the seed of the whole run: the same seed repeats the run exactly
   * @param strength how far a nudge moves a weight, at most: 0.2 is a fifth of itself
   */
  public BotTrainer(Match match, long runSeed, double strength) {
    this(match, runSeed, strength, InstantSource.system());
  }

  /** @param clock what tells the time, to stop a run at its end time */
  public BotTrainer(Match match, long runSeed, double strength, InstantSource clock) {
    this.match = match;
    this.runSeed = runSeed;
    this.strength = strength;
    this.clock = clock;
  }

  /** The best weights found in {@code generations} rounds of nudging, starting from {@code start}. */
  public BotWeights train(BotWeights start, int generations) {
    return train(new TrainingState(start, 0), generations, generation -> { }).best();
  }

  /**
   * Train on from {@code from} until {@code generations} generations are done in all, telling
   * {@code afterEach} about every generation — for saving the state, to resume from.
   */
  public TrainingState train(
      TrainingState from, int generations, Consumer<Generation> afterEach) {
    TrainingState state = from;
    while (state.generation() < generations) state = playGeneration(state, afterEach);
    return state;
  }

  /**
   * Train on from {@code from} until its end time, telling {@code afterEach} about every
   * generation. A generation that has begun is always finished, so the run stops at the first
   * generation that ends after the end time.
   */
  public TrainingState train(TrainingState from, Consumer<Generation> afterEach) {
    TrainingState state = from;
    while (clock.instant().isBefore(state.endsAt())) state = playGeneration(state, afterEach);
    return state;
  }

  /** One generation: a nudged copy of the best plays the best, and the winner goes on. */
  private TrainingState playGeneration(TrainingState state, Consumer<Generation> afterEach) {
    Random chances = chancesOf(state.generation());
    BotWeights challenger = state.best().mutated(chances, strength);
    Outcome outcome = match.play(challenger, state.best(), chances.nextLong());
    boolean challengerKept = outcome.challengerWins() > outcome.bestWins();
    TrainingState next = state.next(challengerKept ? challenger : state.best());
    afterEach.accept(new Generation(next, outcome, challengerKept));
    return next;
  }

  /**
   * A generation's own source of chances, made from the run's seed and its number alone. Not a
   * plain {@code new Random(seed + generation)}: seeds close together start {@link Random} off on
   * nearly the same numbers, so every generation would get nearly the same nudge. Mixed first,
   * they lie far apart.
   */
  private Random chancesOf(int generation) {
    long mixed = new SplittableRandom(runSeed + generation * 0x9E3779B97F4A7C15L).nextLong();
    return new Random(mixed);
  }
}
