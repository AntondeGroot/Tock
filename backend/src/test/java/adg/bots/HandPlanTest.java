package adg.bots;

import static adg.keezen.UnitTests.GameStateUtil.createGame_With_NPlayers;
import static adg.keezen.UnitTests.GameStateUtil.placePawnOnBoard;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.processing.LegalMoves.LegalMove;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.PositionKey;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@link HandPlan}: the move a computer player makes, planned over its whole hand. Four seats;
 * the bot is player 0, with the hand each test gives it.
 */
class HandPlanTest {

  private GameSession engine;
  private GameState gameState;

  @BeforeEach
  void setUp() {
    engine = new GameSession();
    gameState = engine.getGameState();
    createGame_With_NPlayers(gameState, 4);
  }

  @AfterEach
  void tearDown() {
    gameState.tearDown();
    engine.getCardsDeck().reset();
  }

  // With a single card there is no order to plan: the plan is just the best move with it, the
  // same one BestMove picks — here which of three pawns to take 8 steps, one of which would land
  // on player 1's pawn. And it is a move of the real game, not of a copy the plan tried it on.
  @Test
  void withOneCard_thePlanIsTheBestMoveWithIt() {
    placePawnOnBoard(gameState, new PawnId("0", 0), new PositionKey("0", 2));
    placePawnOnBoard(gameState, new PawnId("0", 1), new PositionKey("1", 4));
    placePawnOnBoard(gameState, new PawnId("0", 2), new PositionKey("2", 7));
    placePawnOnBoard(gameState, new PawnId("1", 0), new PositionKey("1", 12));
    List<Card> eight = List.of(new Card().suit(0).value(8).uuid(1));
    engine.getCardsDeck().setHandForTesting("0", eight);

    LegalMove planned = new HandPlan(BotWeights.DEFAULT).of(gameState, "0", eight).orElseThrow();
    LegalMove best = new BestMove(gameState, BotWeights.DEFAULT).of("0", eight).orElseThrow();

    assertEquals(best, planned);
    assertSame(gameState.getPawn(planned.pawn1().getPawnId()), planned.pawn1());
  }

  // The order of a hand matters. Player 0 holds a Jack and a 5, under "must play if possible";
  // its pawn, 10 short of its finish lane, stands 5 behind player 1's pawn, and player 2's pawn is
  // far back. The 5 is the best move on its own: it sends player 1's pawn home. But then the Jack
  // must still be played, and its only swap left throws player 0's pawn back to player 2's. Played
  // first, the Jack swaps with player 1's pawn instead, which leaves player 0's exactly 5 short of
  // its lane — and the 5 brings it in. So the bot plays the Jack now.
  @Test
  void underMustPlay_itPlaysTheJackWhileItHasAGoodSwap_ratherThanBeForcedIntoABadOneLater() {
    gameState.setMustPlayIfPossible(true);
    PawnId mine = new PawnId("0", 0);
    PawnId good = new PawnId("1", 0);
    placePawnOnBoard(gameState, mine, new PositionKey("3", 6));
    placePawnOnBoard(gameState, good, new PositionKey("3", 11));
    placePawnOnBoard(gameState, new PawnId("2", 0), new PositionKey("1", 2));
    Card jack = new Card().suit(0).value(11).uuid(1);
    Card five = new Card().suit(0).value(5).uuid(2);
    List<Card> hand = List.of(five, jack);
    engine.getCardsDeck().setHandForTesting("0", hand);

    LegalMove planned = new HandPlan(BotWeights.DEFAULT).of(gameState, "0", hand).orElseThrow();
    LegalMove bestOnItsOwn = new BestMove(gameState, BotWeights.DEFAULT).of("0", hand).orElseThrow();

    assertEquals(five, bestOnItsOwn.card());
    assertEquals(jack, planned.card());
    assertEquals(good, planned.pawn2().getPawnId());
  }

  // Under "must play if possible" a card that can be played must be: player 0's only card, a 4,
  // walks its pawn 3 short of its finish lane back to 7 short — worse than not moving, but the
  // rule allows no stopping, so the plan plays it. And a card that cannot be played yet waits:
  // with every pawn in the nest a 5 has no move, but once the King has brought one out it has,
  // so the plan plays the King first and the 5 after.
  @Test
  void underMustPlay_aPlayableCardIsPlayedEvenIfWorse_andOneThatCannotYetWaitsItsTurn() {
    gameState.setMustPlayIfPossible(true);
    placePawnOnBoard(gameState, new PawnId("0", 0), new PositionKey("3", 13));
    Card four = new Card().suit(0).value(4).uuid(1);
    engine.getCardsDeck().setHandForTesting("0", List.of(four));

    LegalMove forced =
        new HandPlan(BotWeights.DEFAULT).of(gameState, "0", List.of(four)).orElseThrow();
    assertEquals(-4, forced.stepsPawn1());

    GameSession nestEngine = new GameSession();
    GameState allInNest = nestEngine.getGameState();
    allInNest.setMustPlayIfPossible(true);
    createGame_With_NPlayers(allInNest, 4);
    Card five = new Card().suit(0).value(5).uuid(1);
    Card king = new Card().suit(0).value(13).uuid(2);
    List<Card> hand = List.of(five, king);
    nestEngine.getCardsDeck().setHandForTesting("0", hand);

    List<Integer> order = new HandPlan(BotWeights.DEFAULT).orderOf(allInNest, "0", hand).stream()
        .map(m -> m.card().getValue())
        .toList();
    assertEquals(List.of(13, 5), order);
    allInNest.tearDown();
    nestEngine.getCardsDeck().reset();
  }

  // Without "must play if possible" a player may forfeit instead of moving, and when every move
  // would make things worse, so does the bot: its only card, a 4, would walk its pawn 3 short of
  // its finish lane back to 7 short — so it plays nothing. The same hand under the rule must be
  // played (see above); here the plan is empty, which is the bot's way of saying "forfeit".
  @Test
  void withoutMustPlay_itForfeits_whenEveryMoveMakesThingsWorse() {
    gameState.setMustPlayIfPossible(false);
    placePawnOnBoard(gameState, new PawnId("0", 0), new PositionKey("3", 13));
    List<Card> four = List.of(new Card().suit(0).value(4).uuid(1));
    engine.getCardsDeck().setHandForTesting("0", four);

    assertTrue(new HandPlan(BotWeights.DEFAULT).of(gameState, "0", four).isEmpty());
  }

  // But a step back is not always worse. Player 0's last pawn out, with the other three on finish
  // tiles 17 to 19, stands 4 short of tile 16, the only free one; with exact moves no card brings
  // it in from there. It holds a 4 and a King — the King has no pawn left in the nest to bring
  // out. Walking the 4 back leaves it 8 short, where an 8 does bring it in: so it plays the 4
  // rather than forfeit, though "must play if possible" is off and the 4 takes it further away.
  @Test
  void withoutMustPlay_itWalksAFourBack_whenThatLeavesAPawnOneCardFromItsLastFreeFinishTile() {
    gameState.setMustPlayIfPossible(false);
    gameState.setExactMoveRequired(true);
    placePawnOnBoard(gameState, new PawnId("0", 1), new PositionKey("0", 17));
    placePawnOnBoard(gameState, new PawnId("0", 2), new PositionKey("0", 18));
    placePawnOnBoard(gameState, new PawnId("0", 3), new PositionKey("0", 19));
    PawnId last = new PawnId("0", 0);
    placePawnOnBoard(gameState, last, new PositionKey("3", 12));
    Card four = new Card().suit(0).value(4).uuid(1);
    List<Card> hand = List.of(four, new Card().suit(0).value(13).uuid(2));
    engine.getCardsDeck().setHandForTesting("0", hand);

    LegalMove planned = new HandPlan(BotWeights.DEFAULT).of(gameState, "0", hand).orElseThrow();

    assertEquals(four, planned.card());
    assertEquals(last, planned.pawn1().getPawnId());
    assertEquals(-4, planned.stepsPawn1());
  }

  // A bot must not keep the table waiting: planning a full hand of five takes under a second,
  // even on a busy board and with the cards that have the most moves — the Seven, split every way
  // over three pawns, and the Jack, swapped with every other colour. Measured after one plan has
  // warmed the JVM up, as it is on a server that has been running a while.
  @Test
  void aFullHandOfFive_isPlannedInUnderASecond() {
    gameState.setMustPlayIfPossible(true);
    placePawnOnBoard(gameState, new PawnId("0", 0), new PositionKey("0", 3));
    placePawnOnBoard(gameState, new PawnId("0", 1), new PositionKey("1", 8));
    placePawnOnBoard(gameState, new PawnId("0", 2), new PositionKey("2", 12));
    placePawnOnBoard(gameState, new PawnId("1", 0), new PositionKey("1", 4));
    placePawnOnBoard(gameState, new PawnId("2", 0), new PositionKey("3", 2));
    placePawnOnBoard(gameState, new PawnId("3", 0), new PositionKey("0", 9));
    List<Card> hand = List.of(card(1, 7), card(2, 11), card(3, 1), card(4, 4), card(5, 13));
    engine.getCardsDeck().setHandForTesting("0", hand);
    HandPlan plan = new HandPlan(BotWeights.DEFAULT);
    plan.of(gameState, "0", hand);

    long start = System.nanoTime();
    plan.of(gameState, "0", hand);
    long millis = (System.nanoTime() - start) / 1_000_000;

    assertTrue(millis < 1000, "planned in " + millis + " ms");
  }

  private static Card card(int uuid, int value) {
    return new Card().suit(0).value(value).uuid(uuid);
  }
}
