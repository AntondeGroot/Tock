package adg.keezen.UnitTests;

import static adg.keezen.UnitTests.GameStateUtil.createGame_With_NPlayers;
import static adg.keezen.UnitTests.GameStateUtil.givePlayerCard;
import static adg.keezen.UnitTests.GameStateUtil.givePlayerJack;
import static adg.keezen.UnitTests.GameStateUtil.givePlayerKing;
import static adg.keezen.UnitTests.GameStateUtil.givePlayerSeven;
import static adg.keezen.UnitTests.GameStateUtil.placePawnOnBoard;
import static com.adg.openapi.model.MoveType.MOVE;
import static com.adg.openapi.model.MoveType.ON_BOARD;
import static com.adg.openapi.model.MoveType.SPLIT;
import static com.adg.openapi.model.MoveType.SWITCH;
import static com.adg.openapi.model.TempMessageType.MAKE_MOVE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import adg.keezen.CardsDeckInterface;
import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.processing.LegalMoves;
import adg.processing.MoveAvailabilityChecker;
import adg.processing.MoveDispatch;
import adg.processing.LegalMoves.LegalMove;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveResponse;
import com.adg.openapi.model.MoveResult;
import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.PositionKey;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@link LegalMoves}: every move a player could make now with their cards, which a computer player
 * chooses from. Player "0" of four, whose pawns start in the nest unless a test places them.
 */
class LegalMovesTest {

  private GameState gameState;
  private CardsDeckInterface cardsDeck;

  @BeforeEach
  void setUp() {
    GameSession engine = new GameSession();
    gameState = engine.getGameState();
    cardsDeck = engine.getCardsDeck();
    createGame_With_NPlayers(gameState, 4);
  }

  @AfterEach
  void tearDown() {
    gameState.tearDown();
    cardsDeck.reset();
  }

  // A plain card moves one pawn its number of steps: one move for each pawn out on the track,
  // and none for the two still waiting in the nest, which only an Ace or a King brings out.
  @Test
  void aPlainCard_movesEachPawnOnTheTrack_andNoneInTheNest() {
    Card five = givePlayerCard(cardsDeck, 0, 5);
    placePawnOnBoard(gameState, new PawnId("0", 0), new PositionKey("0", 3));
    placePawnOnBoard(gameState, new PawnId("0", 1), new PositionKey("0", 9));

    List<LegalMove> moves = LegalMoves.of(gameState, "0", List.of(five));

    assertEquals(Set.of(MOVE + " pawn 0 by 5", MOVE + " pawn 1 by 5"), described(moves));
    assertEquals(2, moves.size());
  }

  // A King brings a pawn out of the nest onto the start tile. The four pawns waiting there are
  // interchangeable — whichever comes out, the board ends up the same — so the King is one move,
  // not four the computer player would have to weigh against each other for nothing.
  @Test
  void aKing_bringsOnePawnOut_onceForTheWholeNest() {
    Card king = givePlayerKing(cardsDeck, 0);

    List<LegalMove> moves = LegalMoves.of(gameState, "0", List.of(king));

    assertEquals(1, moves.size());
    assertEquals(ON_BOARD, moves.get(0).type());
    assertEquals("0", moves.get(0).pawn1().getPlayerId());
  }

  // A Seven moves one pawn all 7 steps, or splits them over two pawns. Every split counts — 1 and
  // 6, 2 and 5, … 6 and 1 — and in both orders, as which pawn moves first can decide whether the
  // other gets through. With two pawns far apart nothing is in the way: 2 whole moves, and 6 splits
  // in each of the 2 orders.
  @Test
  void aSeven_movesOnePawnAllTheWay_orSplitsEveryWayInBothOrders() {
    Card seven = givePlayerSeven(cardsDeck, 0);
    placePawnOnBoard(gameState, new PawnId("0", 0), new PositionKey("0", 2));
    placePawnOnBoard(gameState, new PawnId("0", 1), new PositionKey("1", 2));

    List<LegalMove> moves = LegalMoves.of(gameState, "0", List.of(seven));

    Set<String> splits = IntStream.rangeClosed(1, 6).boxed()
        .flatMap(n -> Stream.of(
            SPLIT + " pawn 0 by " + n + ", pawn 1 by " + (7 - n),
            SPLIT + " pawn 1 by " + n + ", pawn 0 by " + (7 - n)))
        .collect(Collectors.toSet());
    Set<String> expected = new HashSet<>(splits);
    expected.addAll(Set.of(MOVE + " pawn 0 by 7", MOVE + " pawn 1 by 7"));
    assertEquals(expected, described(moves));
    assertEquals(2 + 12, moves.size());
  }

  // A Jack swaps one of your pawns on the track with a pawn of another colour on the track. Not
  // two of your own — that changes nothing — and not a pawn still in its nest: player 2's pawns
  // all wait there. So with two own pawns and one of player 1's out, there are two swaps.
  @Test
  void aJack_swapsAnOwnPawn_onlyWithAnotherColourOnTheTrack() {
    Card jack = givePlayerJack(cardsDeck, 0);
    placePawnOnBoard(gameState, new PawnId("0", 0), new PositionKey("0", 5));
    placePawnOnBoard(gameState, new PawnId("0", 1), new PositionKey("0", 9));
    placePawnOnBoard(gameState, new PawnId("1", 0), new PositionKey("1", 5));

    List<LegalMove> moves = LegalMoves.of(gameState, "0", List.of(jack));

    assertEquals(
        Set.of(SWITCH + " pawn 0 with 1:0", SWITCH + " pawn 1 with 1:0"), described(moves));
    assertEquals(2, moves.size());
  }

  // A pawn in the finish lane may still move up it, and a player can want that: making room for
  // the next pawn, or using up a card that would otherwise have to move a pawn somewhere worse.
  // "Must play if possible" never forces such a move, so its checker leaves the lane out — but a
  // computer player choosing a move should see it. Player 0's only pawn out stands on the first
  // finish tile; the rest wait in the nest.
  @Test
  void aPawnInTheFinishLane_canStillMoveUpIt_thoughNoRuleForcesIt() {
    Card two = givePlayerCard(cardsDeck, 0, 2);
    placePawnOnBoard(gameState, new PawnId("0", 0), new PositionKey("0", 16));

    List<LegalMove> moves = LegalMoves.of(gameState, "0", List.of(two));

    assertEquals(Set.of(MOVE + " pawn 0 by 2"), described(moves));
    assertFalse(MoveAvailabilityChecker.hasAvailableMove(gameState, "0", List.of(two)));
  }

  // The list is only useful if the server takes every move on it. From one busy position — pawns
  // on the track, in the finish lane and in the nest, other colours to swap with, and a hand that
  // brings out, steps back, splits and swaps — each move is played for real, on its own fresh copy
  // of the position, through the same path as the moves endpoint.
  @Test
  void everyListedMove_isAcceptedWhenPlayedForReal() {
    int count = LegalMoves.of(gameState, "0", busyPosition(gameState, cardsDeck)).size();
    assertTrue(count > 20, "a busy position offers many moves, got " + count);

    for (int i = 0; i < count; i++) {
      GameSession fresh = new GameSession();
      createGame_With_NPlayers(fresh.getGameState(), 4);
      List<Card> hand = busyPosition(fresh.getGameState(), fresh.getCardsDeck());
      LegalMove move = LegalMoves.of(fresh.getGameState(), "0", hand).get(i);

      MoveResponse response =
          MoveDispatch.dispatch(fresh.getGameState(), "0", move.toRequest("0", MAKE_MOVE));

      assertEquals(MoveResult.CAN_MAKE_MOVE, response == null ? null : response.getResult(),
          "move " + i + ": " + described(move));
      fresh.getGameState().tearDown();
      fresh.getCardsDeck().reset();
    }
  }

  /**
   * Player 0, on turn, with a pawn on the track, one in the finish lane, one in player 1's
   * section and one in the nest; player 1 and player 2 each with a pawn out to swap with. Their
   * hand: Ace, Four, Seven, Jack and King. Returns that hand.
   */
  private static List<Card> busyPosition(GameState state, CardsDeckInterface deck) {
    placePawnOnBoard(state, new PawnId("0", 0), new PositionKey("0", 3));
    placePawnOnBoard(state, new PawnId("0", 1), new PositionKey("0", 16));
    placePawnOnBoard(state, new PawnId("0", 2), new PositionKey("1", 8));
    placePawnOnBoard(state, new PawnId("1", 0), new PositionKey("1", 4));
    placePawnOnBoard(state, new PawnId("2", 0), new PositionKey("2", 10));
    List<Card> hand = List.of(card(1, 1), card(2, 4), card(3, 7), card(4, 11), card(5, 13));
    deck.setHandForTesting("0", hand);
    return hand;
  }

  private static Card card(int uuid, int value) {
    return new Card().suit(0).value(value).uuid(uuid);
  }

  /** Each move described, for comparing lists of moves at a glance. */
  private static Set<String> described(List<LegalMove> moves) {
    return moves.stream().map(LegalMovesTest::described).collect(Collectors.toSet());
  }

  /**
   * A move as "TYPE pawn N by STEPS"; a split adds ", pawn M by STEPS" for its second pawn, and a
   * switch reads "TYPE pawn N with PLAYER:M", naming the other colour's pawn.
   */
  private static String described(LegalMove m) {
    String pawn1 = m.type() + " pawn " + m.pawn1().getPawnId().getPawnNr();
    PawnId other = m.pawn2() == null ? null : m.pawn2().getPawnId();
    return switch (m.type()) {
      case SWITCH -> pawn1 + " with " + other.getPlayerId() + ":" + other.getPawnNr();
      case SPLIT -> pawn1 + " by " + m.stepsPawn1() + ", pawn " + other.getPawnNr() + " by "
          + m.stepsPawn2();
      default -> pawn1 + " by " + m.stepsPawn1();
    };
  }
}
