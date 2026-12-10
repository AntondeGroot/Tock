package adg.bots;

import static adg.keezen.UnitTests.GameStateUtil.createGame_With_NPlayers;
import static adg.keezen.UnitTests.GameStateUtil.placePawnOnBoard;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.processing.LegalMoves;
import adg.processing.LegalMoves.LegalMove;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.PositionKey;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@link BestMove}: the move a computer player makes. Four seats; the bot is player 0, with the
 * hand each test gives it, and pawns in the nest unless a test places them.
 */
class BestMoveTest {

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

  // A pawn just brought out onto its start tile, and a 4 in hand: walking it 4 back lands it 4
  // short of its finish lane, nearly a whole round saved. The bot plays exactly that — not the 8
  // with either pawn, nor the 4 with the pawn further along. No rule says so: the score does.
  @Test
  void withAPawnJustBroughtOut_andAFourInHand_itWalksThatPawnBackFour() {
    // The 8 and the other pawn come first, so picking the first move found would pick wrongly.
    placePawnOnBoard(gameState, new PawnId("0", 0), new PositionKey("1", 3));
    PawnId justOut = new PawnId("0", 1);
    placePawnOnBoard(gameState, justOut, new PositionKey("0", 0));
    Card four = card(2, 4);
    List<Card> hand = List.of(card(1, 8), four);
    engine.getCardsDeck().setHandForTesting("0", hand);

    LegalMove chosen = new BestMove(gameState, BotWeights.DEFAULT).of("0", hand).orElseThrow();

    assertEquals(four, chosen.card());
    assertEquals(justOut, chosen.pawn1().getPawnId());
    assertEquals(-4, chosen.stepsPawn1());
  }

  // Sending an opponent's pawn home costs them everything it had walked. So the bot takes its 5 to
  // land on player 3's pawn, though the 6 with its other pawn — out on its own, in nobody's way —
  // would take a pawn a step further. Player 3's pawn is far from its finish lane, so it is not
  // the extra weight for a pawn nearly home (6b) that tips this, but sending a pawn home as such.
  @Test
  void givenTheChoice_itSendsAnOpponentHome_ratherThanMakeAQuietMove() {
    // The quiet move comes first, so picking the first move found would pick wrongly.
    placePawnOnBoard(gameState, new PawnId("0", 0), new PositionKey("2", 9));
    PawnId hunter = new PawnId("0", 1);
    placePawnOnBoard(gameState, hunter, new PositionKey("0", 3));
    placePawnOnBoard(gameState, new PawnId("3", 0), new PositionKey("0", 8));
    Card five = card(2, 5);
    List<Card> hand = List.of(card(1, 6), five);
    engine.getCardsDeck().setHandForTesting("0", hand);

    LegalMove chosen = new BestMove(gameState, BotWeights.DEFAULT).of("0", hand).orElseThrow();

    assertEquals(five, chosen.card());
    assertEquals(hunter, chosen.pawn1().getPawnId());
  }

  // In a team game the teammate's pawn is fair game by the rules — landing on it sends it home
  // like any other — but that costs the team everything it had walked. Player 0's 5 would land on
  // its teammate's pawn (player 2 sits opposite); it plays the 2 instead, though that takes it
  // less far. The 5 comes first, and is a legal move, so this is a choice the bot really makes.
  @Test
  void inATeamGame_itDoesNotSendItsTeammateHome_whenItHasAnotherMove() {
    GameSession teamEngine = new GameSession();
    GameState teamGame = teamEngine.getGameState();
    teamGame.setTeamPlay(true);
    createGame_With_NPlayers(teamGame, 4);
    placePawnOnBoard(teamGame, new PawnId("0", 0), new PositionKey("0", 3));
    placePawnOnBoard(teamGame, new PawnId("2", 0), new PositionKey("0", 8));
    Card five = card(1, 5);
    Card two = card(2, 2);
    List<Card> hand = List.of(five, two);
    teamEngine.getCardsDeck().setHandForTesting("0", hand);

    LegalMove chosen = new BestMove(teamGame, BotWeights.DEFAULT).of("0", hand).orElseThrow();

    assertTrue(LegalMoves.of(teamGame, "0", hand).stream().anyMatch(m -> m.card() == five));
    assertEquals(two, chosen.card());
    teamGame.tearDown();
    teamEngine.getCardsDeck().reset();
  }

  // A pawn resting on its own start tile holds up whoever comes behind it, so with player 3's pawn
  // stuck 5 steps behind it, the bot plays its 6 with its other pawn and leaves the blocker where
  // it is. In a team game, with its teammate's pawn stuck there instead, it moves the blocker on
  // and lets its teammate through. Either 6 takes a pawn equally far, so the blocking decides.
  // Each time the move the bot should not make comes first.
  @Test
  void itKeepsABlockerOnItsStartTile_unlessOnlyItsTeammateIsBehindIt() {
    PawnId blocker = new PawnId("0", 0);
    PawnId other = new PawnId("0", 1);
    placePawnOnBoard(gameState, blocker, new PositionKey("0", 0));
    placePawnOnBoard(gameState, other, new PositionKey("1", 5));
    placePawnOnBoard(gameState, new PawnId("3", 0), new PositionKey("3", 11));
    List<Card> six = List.of(card(1, 6));
    engine.getCardsDeck().setHandForTesting("0", six);

    LegalMove chosen = new BestMove(gameState, BotWeights.DEFAULT).of("0", six).orElseThrow();
    assertEquals(other, chosen.pawn1().getPawnId());

    GameSession teamEngine = new GameSession();
    GameState teamGame = teamEngine.getGameState();
    teamGame.setTeamPlay(true);
    createGame_With_NPlayers(teamGame, 4);
    PawnId teamBlocker = new PawnId("0", 1);
    placePawnOnBoard(teamGame, new PawnId("0", 0), new PositionKey("1", 5));
    placePawnOnBoard(teamGame, teamBlocker, new PositionKey("0", 0));
    placePawnOnBoard(teamGame, new PawnId("2", 0), new PositionKey("3", 11));
    teamEngine.getCardsDeck().setHandForTesting("0", six);

    LegalMove inTeam = new BestMove(teamGame, BotWeights.DEFAULT).of("0", six).orElseThrow();
    assertEquals(teamBlocker, inTeam.pawn1().getPawnId());
    teamGame.tearDown();
    teamEngine.getCardsDeck().reset();
  }

  // Player 1's pawn on player 0's tile 6 is 10 steps from its finish lane: one card and it is in,
  // for good. Player 0's Jack swaps it with player 0's own pawn at the start of player 1's section,
  // where player 1's pawn has nearly the whole round to go again. Player 0's pawn ends up 12 steps
  // further from home than it was, and the 5 would have taken it 5 nearer — yet setting the other
  // pawn back 52 steps is worth more. (That alone decides it here; that the pawn was nearly in adds
  // to it — see the score's own test of that.) The 5 comes first.
  @Test
  void withAJack_itSwapsAnOpponentNearlyHomeBackARound_thoughItsOwnPawnLosesGround() {
    PawnId mine = new PawnId("0", 0);
    placePawnOnBoard(gameState, mine, new PositionKey("1", 2));
    PawnId nearlyHome = new PawnId("1", 0);
    placePawnOnBoard(gameState, nearlyHome, new PositionKey("0", 6));
    Card jack = card(2, 11);
    List<Card> hand = List.of(card(1, 5), jack);
    engine.getCardsDeck().setHandForTesting("0", hand);

    LegalMove chosen = new BestMove(gameState, BotWeights.DEFAULT).of("0", hand).orElseThrow();

    assertEquals(jack, chosen.card());
    assertEquals(nearlyHome, chosen.pawn2().getPawnId());
  }

  private static Card card(int uuid, int value) {
    return new Card().suit(0).value(value).uuid(uuid);
  }
}
