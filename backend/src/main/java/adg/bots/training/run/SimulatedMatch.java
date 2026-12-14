package adg.bots.training.run;

import adg.bots.BotWeights;
import adg.bots.training.BotTrainer;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * A match between two sets of weights, played as simulated two-player games. Each deal is played
 * twice, the seats swapped the second time: so neither the luck of the cards nor going first
 * decides the match, only how well the weights play. A game called off without a winner counts
 * for neither.
 *
 * <p>The deals are independent, so they can be played side by side on several threads — the
 * Raspberry Pi has four cores. Which cards each deal gets is drawn first, one after another, so
 * the match comes out the same however many threads play it.
 */
public final class SimulatedMatch implements BotTrainer.Match {

  private static final String FIRST_SEAT = "seat-0";

  private final GameSimulator simulator;
  private final int deals;
  private final int threads;

  /** @param deals how many deals the match plays — each twice, so twice as many games */
  public SimulatedMatch(GameSimulator simulator, int deals) {
    this(simulator, deals, 1);
  }

  /** @param threads how many deals are played side by side */
  public SimulatedMatch(GameSimulator simulator, int deals, int threads) {
    this.simulator = simulator;
    this.deals = deals;
    this.threads = threads;
  }

  @Override
  public BotTrainer.Outcome play(BotWeights challenger, BotWeights best, long seed) {
    Random dealer = new Random(seed);
    List<Long> cards = new ArrayList<>();
    for (int deal = 0; deal < deals; deal++) cards.add(dealer.nextLong());

    int challengerWins = 0;
    int bestWins = 0;
    try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
      List<Future<int[]>> played = new ArrayList<>();
      for (long deal : cards) played.add(pool.submit(() -> playDeal(challenger, best, deal)));
      for (Future<int[]> deal : played) {
        int[] wins = deal.get();
        challengerWins += wins[0];
        bestWins += wins[1];
      }
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("match interrupted", e);
    } catch (ExecutionException e) {
      throw new IllegalStateException("a game of the match failed", e.getCause());
    }
    return new BotTrainer.Outcome(challengerWins, bestWins);
  }

  /** One deal, played from both seats: the challenger's wins, then the best's. */
  private int[] playDeal(BotWeights challenger, BotWeights best, long cards) {
    String first = simulator.play(List.of(challenger, best), cards).winner();
    String swapped = simulator.play(List.of(best, challenger), cards).winner();
    int challengerWins = 0;
    int bestWins = 0;
    if (FIRST_SEAT.equals(first)) challengerWins++;
    else if (first != null) bestWins++;
    if (FIRST_SEAT.equals(swapped)) bestWins++;
    else if (swapped != null) challengerWins++;
    return new int[] {challengerWins, bestWins};
  }
}
