package adg.bots.training.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import adg.bots.BotWeights;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * {@link GameSimulator}: a whole game between bots, played on its own, as training needs — through
 * the game's own rules, with the bots choosing as they do at a real table.
 */
class GameSimulatorTest {

  private static final int ENOUGH_TURNS = 5_000;

  // Four bots play a game to its end: one of them is the first to bring all four pawns home, and
  // in all the turns it took, the game never refused a move or forfeit a bot chose — so what the
  // bots learn from such games is learnt by the game's real rules.
  @Test
  void fourBotsPlayAGameToItsEnd_withAWinner_andNoMoveRefused() {
    GameSimulator.Result result =
        new GameSimulator(ENOUGH_TURNS).play(Collections.nCopies(4, BotWeights.DEFAULT));

    assertNotNull(result.winner(), "a winner, after " + result.turns() + " turns");
    assertTrue(result.turns() < ENOUGH_TURNS);
    assertEquals(0, result.refused());
  }

  // Training compares weights on the same games, so a game must be one that can be played again:
  // the same seed deals the same cards, and the bots, choosing the same way, play the same game —
  // the same winner, after the same number of turns, every pawn ending on the same tile. Another
  // seed deals another game.
  @Test
  void theSameSeed_playsTheSameGameAgain_moveForMove() {
    GameSimulator simulator = new GameSimulator(ENOUGH_TURNS);
    List<BotWeights> fourBots = Collections.nCopies(4, BotWeights.DEFAULT);

    GameSimulator.Result first = simulator.play(fourBots, 42);
    GameSimulator.Result again = simulator.play(fourBots, 42);
    GameSimulator.Result another = simulator.play(fourBots, 43);

    assertEquals(first, again);
    assertNotEquals(first.end(), another.end());
  }

  // A game must end, or training would wait forever: bots that, say, only ever forfeit never get a
  // pawn home. So a game that has not been won within its cap of turns is called off — here after
  // 10 turns, far too few for anyone to win — and reports no winner, rather than running on.
  @Test
  void aGameNotWonWithinItsCapOfTurns_isCalledOff_withoutAWinner() {
    GameSimulator.Result result =
        new GameSimulator(10).play(Collections.nCopies(2, BotWeights.DEFAULT), 42);

    assertNull(result.winner());
    assertEquals(10, result.turns());
  }

  // Training can only work if better weights win more games. Against weights that count walking
  // away from home as good, the hand-set weights win nearly every game: six games, each its own
  // deal, the two swapping seats each game so that going first decides nothing.
  @Test
  void betterWeights_winMoreGames() {
    BotWeights backwards = new BotWeights(-1.0, 10.0, 0.3, 2.0, 1.0, 1.0, 0.5, 8.0, 8.0);
    GameSimulator simulator = new GameSimulator(ENOUGH_TURNS);

    int defaultWins = 0;
    for (long seed = 1; seed <= 6; seed++) {
      boolean defaultFirst = seed % 2 == 0;
      List<BotWeights> seats = defaultFirst
          ? List.of(BotWeights.DEFAULT, backwards)
          : List.of(backwards, BotWeights.DEFAULT);
      String winner = simulator.play(seats, seed).winner();
      if ((defaultFirst ? "seat-0" : "seat-1").equals(winner)) defaultWins++;
    }

    assertTrue(defaultWins >= 5, "the hand-set weights won " + defaultWins + " of 6");
  }

  // Training plays thousands of games, on a Raspberry Pi that is several times slower than a
  // laptop — so a game must be quick. A whole game of four bots takes well under ten seconds here
  // (about two and a half on a laptop), measured once a first game has warmed the JVM up, as it is
  // for every game after the first in a training run.
  @Test
  void aGameOfFourBots_takesWellUnderTenSeconds() {
    GameSimulator simulator = new GameSimulator(ENOUGH_TURNS);
    simulator.play(Collections.nCopies(2, BotWeights.DEFAULT), 7);

    long start = System.nanoTime();
    simulator.play(Collections.nCopies(4, BotWeights.DEFAULT), 7);
    long millis = (System.nanoTime() - start) / 1_000_000;

    assertTrue(millis < 10_000, "a game of four bots took " + millis + " ms");
  }
}
