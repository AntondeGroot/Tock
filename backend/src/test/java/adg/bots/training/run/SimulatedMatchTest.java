package adg.bots.training.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import adg.bots.BotWeights;
import adg.bots.training.BotTrainer;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** {@link SimulatedMatch}: a match between two sets of weights, played as real games. */
class SimulatedMatchTest {

  // A match must be fair, so that only the weights decide it. Each deal is played twice, the
  // seats swapped: two equal sets of weights then win each deal once apiece, and the match ends
  // level. Against weights that count walking away from home as good, the hand-set weights win
  // the match outright.
  @Test
  void aMatchPlaysEachDealFromBothSeats_soOnlyTheWeightsDecideIt() {
    SimulatedMatch match = new SimulatedMatch(new GameSimulator(5_000), 3);

    BotTrainer.Outcome even = match.play(BotWeights.DEFAULT, BotWeights.DEFAULT, 11);
    assertEquals(even.challengerWins(), even.bestWins());
    assertEquals(6, even.challengerWins() + even.bestWins(), "every game won by someone");

    BotWeights backwards = new BotWeights(-1.0, 10.0, 0.3, 2.0, 1.0, 1.0, 0.5, 8.0, 8.0);
    BotTrainer.Outcome clear = match.play(BotWeights.DEFAULT, backwards, 11);
    assertTrue(clear.challengerWins() > clear.bestWins(), "" + clear);
  }

  // On the Raspberry Pi a match plays its deals side by side, on several threads. That must not
  // change how it comes out: the games share nothing, and each deal's cards are drawn before any
  // is played. So a match between the hand-set weights and a nudge of them ends the same on one
  // thread as on three.
  @Test
  void aMatchPlayedOnSeveralThreads_comesOutAsOnOne() {
    BotWeights nudged = BotWeights.DEFAULT.mutated(new Random(21), 0.4);
    GameSimulator simulator = new GameSimulator(5_000);

    BotTrainer.Outcome alone =
        new SimulatedMatch(simulator, 4, 1).play(nudged, BotWeights.DEFAULT, 9);
    BotTrainer.Outcome together =
        new SimulatedMatch(simulator, 4, 3).play(nudged, BotWeights.DEFAULT, 9);

    assertEquals(alone, together);
  }
}
