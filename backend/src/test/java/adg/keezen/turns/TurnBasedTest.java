package adg.keezen.turns;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import adg.keezen.CardsDeckInterface;
import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.keezen.TestGames;
import adg.keezen.TestPawns;
import adg.keezen.TestTurns;
import com.adg.openapi.model.Card;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Whose turn it is, on the real deck: three players "0", "1", "2" seated in that order, dealt 5
 * cards in the first round, then 4, 4, and 5 again.
 */
class TurnBasedTest {

  private GameState gameState;
  private CardsDeckInterface cardsDeck;

  @BeforeEach
  void setUp() {
    GameSession engine = new GameSession();
    gameState = engine.getGameState();
    cardsDeck = engine.getCardsDeck();

    TestGames.withPlayers(gameState, 3);
  }

  @AfterEach
  void tearDown() {
    gameState.tearDown();
    cardsDeck.reset();
    gameState.stop();
  }

  // ── Forfeiting ────────────────────────────────────────────────────────────

  @Test
  void aPlayerWhoForfeits_isOutForTheRound_andTheTurnPassesOn() {
    // WHEN
    gameState.processOnForfeit("0");

    // THEN
    assertEquals(List.of("1", "2"), gameState.getActivePlayers());
    assertEquals("1", gameState.getPlayerIdTurn());
  }

  @Test
  void aPlayerWhoForfeits_losesTheirHand() {
    // WHEN
    gameState.processOnForfeit("0");

    // THEN
    assertEquals(Map.of("0", 0, "1", 5, "2", 5), cardsDeck.getNrOfCardsPerPlayer());
  }

  @Test
  void aPlayerWhoForfeited_isSkipped() {
    // GIVEN
    gameState.processOnForfeit("0");
    TestTurns.playATurn(gameState, cardsDeck, "1");

    // WHEN
    TestTurns.playATurn(gameState, cardsDeck, "2");

    // THEN
    assertEquals("1", gameState.getPlayerIdTurn());
  }

  @Test
  void aPlayerWhoForfeitsAfterOthersHavePlayed_isSkippedToo() {
    // GIVEN
    TestTurns.playATurn(gameState, cardsDeck, "0");
    gameState.processOnForfeit("1");
    TestTurns.playATurn(gameState, cardsDeck, "2");

    // WHEN
    TestTurns.playATurn(gameState, cardsDeck, "0");

    // THEN
    assertTrue(cardsDeck.getCardsForPlayer("1").isEmpty());
    assertEquals("2", gameState.getPlayerIdTurn());
  }

  @Test
  void onceEveryoneHasForfeited_everyoneIsBackInTheNextRound() {
    // WHEN
    gameState.processOnForfeit("0");
    gameState.processOnForfeit("1");
    gameState.processOnForfeit("2");

    // THEN
    assertEquals(List.of("0", "1", "2"), gameState.getActivePlayers());
  }

  // ── Cards in hand ─────────────────────────────────────────────────────────

  @Test
  void playingACard_takesItFromTheHand() {
    // WHEN
    TestTurns.playATurn(gameState, cardsDeck, "0");

    // THEN
    assertEquals(Map.of("0", 4, "1", 5, "2", 5), cardsDeck.getNrOfCardsPerPlayer());
  }

  @ParameterizedTest(name = "after {0} round(s) everyone is dealt {1}")
  @CsvSource({"1, 4", "2, 4", "3, 5"})
  void afterRoundsWhereEveryoneForfeits_everyoneIsDealtTheNextHand(int rounds, int cards) {
    // WHEN
    for (int i = 0; i < rounds; i++) {
      gameState.processOnForfeit("0");
      gameState.processOnForfeit("1");
      gameState.processOnForfeit("2");
    }

    // THEN
    assertEquals(Map.of("0", cards, "1", cards, "2", cards), cardsDeck.getNrOfCardsPerPlayer());
  }

  // ── Playing the last card ─────────────────────────────────────────────────

  @Test
  void theOnlyPlayerLeftInTheRound_keepsTheTurnUntilTheirHandIsEmpty() {
    // GIVEN
    gameState.processOnForfeit("0");
    gameState.processOnForfeit("1");

    for (int cardsLeft = 4; cardsLeft > 0; cardsLeft--) {
      // WHEN
      TestTurns.playATurn(gameState, cardsDeck, "2");

      // THEN
      assertEquals("2", gameState.getPlayerIdTurn());
      assertEquals(cardsLeft, cardsDeck.getCardsForPlayer("2").size());
    }
  }

  @Test
  void aPlayerWhoHasPlayedTheirLastCard_isOutForTheRound() {
    // GIVEN
    playLaps(4, "0", "1", "2");

    // WHEN
    TestTurns.playATurn(gameState, cardsDeck, "0");
    TestTurns.playATurn(gameState, cardsDeck, "1");

    // THEN
    assertEquals(List.of("2"), gameState.getActivePlayers());
  }

  @ParameterizedTest(name = "{0} starts and plays their last card → {1} is next")
  @CsvSource({"1, 2", "2, 0"})
  void aPlayerWhoPlaysTheirLastCard_passesTheTurnToTheNextSeat(String starter, String next) {
    // GIVEN
    gameState.setPlayerIdTurn(starter);
    playLaps(4, starter, seatAfter(starter), seatAfter(seatAfter(starter)));

    // WHEN
    TestTurns.playATurn(gameState, cardsDeck, starter);

    // THEN
    assertEquals(next, gameState.getPlayerIdTurn());
  }

  @Test
  void whenTheNextSeatForfeits_afterALastCard_theTurnSkipsAhead() {
    // GIVEN
    gameState.setPlayerIdTurn("2");
    playLaps(4, "2", "0", "1");

    // WHEN
    TestTurns.playATurn(gameState, cardsDeck, "2");
    gameState.processOnForfeit("0");

    // THEN
    assertEquals("1", gameState.getPlayerIdTurn());
  }

  @Test
  void onceTheOthersHaveFinished_theLastPlayerKeepsTheTurn() {
    // GIVEN
    ArrayList<String> winners = new ArrayList<>();
    TestPawns.fillFinish(gameState, "0");
    gameState.checkForWinners(winners);
    TestPawns.fillFinish(gameState, "2");
    gameState.checkForWinners(winners);

    // WHEN
    gameState.processOnForfeit("0");
    TestTurns.playRemainingCards(gameState, cardsDeck, "1");
    gameState.processOnForfeit("2");

    // THEN
    assertEquals("1", gameState.getPlayerIdTurn());
    for (int round = 0; round < 3; round++) {
      gameState.processOnForfeit("1");
      assertEquals("1", gameState.getPlayerIdTurn());
    }
  }

  // ── Who starts the next round ─────────────────────────────────────────────

  /**
   * Each round starts one seat further than the one before, whoever ended it. A step is "0 plays"
   * (one card), "0 plays out" (the rest of their hand) or "0 forfeits"; ";" marks a new round.
   */
  @ParameterizedTest(name = "{0} → {1} starts")
  @CsvSource(
      delimiter = '|',
      textBlock =
          """
          0 plays, 1 forfeits, 2 forfeits, 0 plays out                                     | 1
          0 plays, 1 plays, 2 forfeits, 0 forfeits, 1 plays out                            | 1
          0 forfeits, 1 plays, 2 forfeits, 1 plays out                                     | 1
          0 forfeits, 1 forfeits, 2 plays out                                              | 1
          0 forfeits, 1 forfeits, 2 forfeits                                               | 1
          0 forfeits, 1 forfeits, 2 forfeits; 1 forfeits, 2 forfeits, 0 plays out          | 2
          0 forfeits, 1 forfeits, 2 forfeits; 1 plays, 2 forfeits, 0 forfeits, 1 plays out | 2
          0 forfeits, 1 forfeits, 2 forfeits; 1 forfeits, 2 plays, 0 forfeits, 2 plays out | 2
          0 forfeits, 1 forfeits, 2 forfeits; 1 forfeits, 2 forfeits, 0 forfeits           | 2
          0 forfeits, 1 forfeits, 2 forfeits; 1 forfeits, 2 forfeits, 0 forfeits; \
            2 forfeits, 0 plays, 1 forfeits, 0 plays out                                   | 0
          0 forfeits, 1 forfeits, 2 forfeits; 1 forfeits, 2 forfeits, 0 forfeits; \
            2 forfeits, 0 forfeits, 1 plays out                                            | 0
          0 forfeits, 1 forfeits, 2 forfeits; 1 forfeits, 2 forfeits, 0 forfeits; \
            2 plays, 0 forfeits, 1 forfeits, 2 plays out                                   | 0
          0 forfeits, 1 forfeits, 2 forfeits; 1 forfeits, 2 forfeits, 0 forfeits; \
            2 forfeits, 0 forfeits, 1 forfeits                                             | 0
          """)
  void eachRound_startsOneSeatFurther(String steps, String startsTheNextRound) {
    // WHEN
    play(steps);

    // THEN
    assertEquals(startsTheNextRound, gameState.getPlayerIdTurn());
  }

  @Test
  void ThreeRoundsArePlayed_NumberOfUniqueCards_39_bugfix() {
    // I discovered that not enough kings and aces were given

    // GIVEN, WHEN
    ArrayList<Card> cards = new ArrayList<>();
    for (int i = 0; i < 3; i++) {
      gameState.setPlayerIdTurn("0");
      cards.addAll(cardsDeck.getCardsForPlayer("0"));
      gameState.processOnForfeit("0");
      cards.addAll(cardsDeck.getCardsForPlayer("1"));
      gameState.processOnForfeit("1");
      cards.addAll(cardsDeck.getCardsForPlayer("2"));
      gameState.processOnForfeit("2");
    }

    // THEN
    HashSet<Card> cardSet = new HashSet<>(cards);
    assertEquals(13 * 3, cards.size());
    assertEquals(13 * 3, cardSet.size());
  }

  // ── Helpers ───────────────────────────────────────────────────────────────

  /** Play the steps of {@link #eachRound_startsOneSeatFurther}, in order. */
  private void play(String steps) {
    for (String step : steps.split("[,;]")) {
      String[] playerAndAction = step.trim().split(" ", 2);
      String player = playerAndAction[0];
      switch (playerAndAction[1]) {
        case "plays" -> TestTurns.playATurn(gameState, cardsDeck, player);
        case "plays out" -> TestTurns.playRemainingCards(gameState, cardsDeck, player);
        case "forfeits" -> gameState.forfeitPlayer(player);
        default -> throw new IllegalArgumentException("Unknown step: " + step);
      }
    }
  }

  /** Every player in {@code seats} plays one card, {@code laps} times over. */
  private void playLaps(int laps, String... seats) {
    for (int lap = 0; lap < laps; lap++) {
      for (String seat : seats) {
        TestTurns.playATurn(gameState, cardsDeck, seat);
      }
    }
  }

  private static String seatAfter(String seat) {
    return String.valueOf((Integer.parseInt(seat) + 1) % 3);
  }
}
