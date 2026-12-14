package adg.keezen.finish;

import static adg.keezen.BoardNotation.pawnId;
import static adg.keezen.BoardNotation.tile;
import static com.adg.openapi.model.MoveResult.CANNOT_MAKE_MOVE;
import static org.junit.jupiter.api.Assertions.*;

import adg.keezen.CardsDeckInterface;
import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.keezen.TestCards;
import adg.keezen.TestGames;
import adg.keezen.TestMoves;
import adg.keezen.TestPawns;
import adg.processing.ProcessOnMove;
import adg.processing.ProcessOnSplit;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveRejectionReason;
import com.adg.openapi.model.MoveRequest;
import com.adg.openapi.model.MoveResponse;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.PositionKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Verifies that when exactMoveRequired=true, any move that would cause a
 * direction reversal is rejected with CANNOT_MAKE_MOVE. Covers all four
 * reversal sites in ProcessOnMove.
 *
 * <p>Board layout (8 players, playerInt = index):
 *   Section "0" tiles 0-15  →  "1" tiles 0-15  →  ... →  "7" tiles 0-15
 *   Player "1" finish tiles: (1,16)-(1,19)
 *   Last section before player "1"'s finish: section "0"
 */
class ExactMoveRequiredTest {

  private MoveResponse moveResponse;

  private GameState gameState;
  private CardsDeckInterface cardsDeck;

  @BeforeEach
  void setUp() {
    GameSession engine = new GameSession();
    gameState = engine.getGameState();
    cardsDeck = engine.getCardsDeck();
    TestGames.withPlayers(gameState, 8);
    gameState.setExactMoveRequired(true);
    moveResponse = new MoveResponse();
  }

  /**
   * With exactMoveRequired, any move that would make the pawn turn back is refused, and the pawn
   * stays where it was. Pawns are "player#pawn", tiles "section/tile"; player 1's finish is
   * 1/16 to 1/19, reached from section 0.
   */
  @ParameterizedTest(name = "{0}")
  @CsvSource(delimiter = '|', textBlock = """
    forward into an occupied start tile                   | 0#0 | 0/15 | 1#0 1/0            |  2
    forward from further back into an occupied start tile | 0#0 | 0/14 | 1#0 1/0            |  5
    backward through an occupied start tile               | 0#0 | 1/2  | 1#0 1/0            | -4
    backward exactly onto an occupied start tile          | 0#0 | 1/4  | 1#0 1/0            | -4
    backward through a start tile its owner occupies      | 1#0 | 0/3  | 0#0 0/0            | -5
    into the finish while its first tile is taken         | 1#0 | 0/15 | 1#1 1/16           |  1
    past the taken first finish tile                      | 1#0 | 0/13 | 1#1 1/16           |  6
    into the taken finish, an own pawn on 1/15 too        | 1#0 | 0/14 | 1#1 1/16; 1#2 1/15 |  2
    into the finish and past its end                      | 1#0 | 0/14 |                    |  8
    ping-pong between own pawns in the finish             | 1#0 | 1/17 | 1#1 1/16; 1#2 1/19 |  3
    backward ping-pong from the end of the finish         | 1#0 | 1/19 | 1#1 1/16           | -5
    forward ping-pong from the end of the finish          | 1#0 | 1/19 | 1#1 1/16           |  5
    past the end of the finish                            | 1#0 | 1/18 |                    |  3
    past the end and back out of the finish               | 1#0 | 1/18 |                    |  5
    """)
  void aMoveThatWouldTurnBack_isRefusedAndThePawnStays(
      String situation, String mover, String from, String others, int steps) {
    // GIVEN
    PawnId moverId = pawnId(mover);
    Card card = TestCards.add(cardsDeck, Integer.parseInt(moverId.getPlayerId()), steps);
    Pawn pawn = TestPawns.place(gameState, moverId, tile(from));
    placeOthers(others);

    // WHEN
    ProcessOnMove.process(gameState, TestMoves.move(pawn, card), moveResponse);

    // THEN
    assertEquals(CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertNull(moveResponse.getPawn1());
    assertEquals(tile(from), gameState.getPawn(pawn).getCurrentTileId());
  }

  /**
   * A move that lands straight on its tile, without turning back, is still allowed: what
   * exactMoveRequired forbids is bouncing, not being boxed in by own pawns. (The deck's only
   * backward card is the 4; the -2 row pins the engine rule itself.)
   */
  @ParameterizedTest(name = "{0}")
  @CsvSource(delimiter = '|', textBlock = """
    exactly onto the last finish tile         | 1#0 | 0/14 |          |  5 | 1/19
    forward, an own pawn right behind it      | 1#0 | 1/18 | 1#1 1/17 |  1 | 1/19
    backward, short of the own pawn behind it | 1#0 | 1/19 | 1#1 1/16 | -2 | 1/17
    """)
  void aMoveThatLandsWithoutTurningBack_isAllowed(
      String situation, String mover, String from, String others, int steps, String landing) {
    // GIVEN
    PawnId moverId = pawnId(mover);
    Card card = TestCards.add(cardsDeck, Integer.parseInt(moverId.getPlayerId()), steps);
    Pawn pawn = TestPawns.place(gameState, moverId, tile(from));
    placeOthers(others);

    // WHEN
    ProcessOnMove.process(gameState, TestMoves.move(pawn, card), moveResponse);

    // THEN
    assertNotEquals(CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertEquals(tile(landing), gameState.getPawn(pawn).getCurrentTileId());
  }

  @Test
  void enteringFinish_BlockedByOwnPawnInFinish_NamesThatPawnsTile() {
    // pawn "1" at (0,13) + 6 steps → would reach (1,19), but its own pawn at (1,16) is in the way
    // GIVEN
    Card card = TestCards.add(cardsDeck, 1, 6);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("1", 0), new PositionKey("0", 13));
    TestPawns.place(gameState, new PawnId("1", 1), new PositionKey("1", 16));

    // WHEN
    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    // THEN the preview can mark the pawn that blocks the path
    assertEquals(new PositionKey("1", 16), moveResponse.getBlockedTile());
  }

  @Test
  void enteringFinish_BounceReturnsToStartingTile_CannotMove() {
    // pawn "1" at (0,12) + 6 steps → 13, 14, 15, then (1,16) is blocked by an own pawn, so it
    // bounces and walks back 14, 13, 12 — landing on the very tile it started from.
    // → without setting: the pawn "moves" to (0,12); with the setting it must be refused, and the
    //   player told the exact step count that reaches the wall: 3, landing on (0,15).
    // GIVEN
    Card card = TestCards.add(cardsDeck, 1, 6);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("1", 0), new PositionKey("0", 12));
    Pawn blocker = TestPawns.place(gameState, new PawnId("1", 1), new PositionKey("1", 16));

    // WHEN
    MoveRequest moveMessage = TestMoves.move(pawn1, card);
    ProcessOnMove.process(gameState, moveMessage, moveResponse);

    // THEN
    assertEquals(CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertEquals(MoveRejectionReason.MUST_MOVE_EXACT_STEPS, moveResponse.getRejectionReason());
    assertEquals(3, moveResponse.getRejectionDetail());
    assertEquals(new PositionKey("0", 12), gameState.getPawn(pawn1).getCurrentTileId());
  }

  @Test
  void alreadyOnFinish_LooselyClosedIn_Split7_CleanForwardMove_IsAllowed() {
    // Reproduces the user-reported bug: split 7 with one pawn going 18→19 (clean
    // forward move) and the other pawn moving 6 steps on the board.  The first pawn
    // has an own pawn at (1,17) behind it so isPawnLooselyClosedIn fires.  With
    // exactMoveRequired this was incorrectly rejected.
    // GIVEN
    Card card = TestCards.replaceFirstWithSeven(cardsDeck, 1);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("1", 0), new PositionKey("1", 18));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("1", 1), new PositionKey("0", 4));
    Pawn bystander = TestPawns.place(gameState, new PawnId("1", 2), new PositionKey("1", 17));

    // WHEN: pawn1 moves 1 step (18→19), pawn2 moves 6 steps
    MoveRequest moveMessage = TestMoves.split(pawn1, 1, pawn2, 6, card);
    ProcessOnSplit.process(gameState, moveMessage, moveResponse);

    // THEN
    assertNotEquals(CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertEquals(new PositionKey("1", 19), gameState.getPawn(pawn1).getCurrentTileId());
    assertEquals(new PositionKey("0", 10), gameState.getPawn(pawn2).getCurrentTileId());
  }

  @Test
  void split7_PingPongOnFinish_CannotMove() {
    // The reported bug, played as a split: pawns on 16, 17 and 19 plus one on the board.
    // Splitting 3/4 makes the pawn on 17 ping-pong between its own pawns and land on (1,18),
    // while the board pawn's 4 steps are a perfectly legal move — the whole split must still
    // be rejected, and neither pawn may move.
    // GIVEN
    Card card = TestCards.replaceFirstWithSeven(cardsDeck, 1);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("1", 0), new PositionKey("1", 17));
    Pawn wallBehind = TestPawns.place(gameState, new PawnId("1", 1), new PositionKey("1", 16));
    Pawn wallAhead = TestPawns.place(gameState, new PawnId("1", 2), new PositionKey("1", 19));
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("1", 3), new PositionKey("0", 4));

    // WHEN
    MoveRequest moveMessage = TestMoves.split(pawn1, 3, pawn2, 4, card);
    ProcessOnSplit.process(gameState, moveMessage, moveResponse);

    // THEN
    assertEquals(CANNOT_MAKE_MOVE, moveResponse.getResult());
    assertEquals(new PositionKey("1", 17), gameState.getPawn(pawn1).getCurrentTileId());
    assertEquals(new PositionKey("0", 4), gameState.getPawn(pawn2).getCurrentTileId());
  }

  /** "1#1 1/16; 1#2 1/15": put each pawn on its tile. Empty means no other pawns. */
  private void placeOthers(String others) {
    if (others == null) return;
    for (String pawnOnTile : others.split(";")) {
      String[] parts = pawnOnTile.trim().split(" ");
      TestPawns.place(gameState, pawnId(parts[0]), tile(parts[1]));
    }
  }
}
