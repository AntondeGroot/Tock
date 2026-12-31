package adg.keezen.sevensplit;

import static org.junit.jupiter.api.Assertions.assertEquals;

import adg.keezen.BoardNotation;
import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.keezen.TestCards;
import adg.keezen.TestGames;
import adg.keezen.TestPawns;
import adg.processing.legal.CapturingSplit;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveRequest;
import java.util.Arrays;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** {@link CapturingSplit}: dividing a Seven so that one of the two pawns captures a given pawn. */
class CapturingSplitTest {

  /**
   * Player 0 splits a Seven over their pawns 0 and 1, in that order, and points at pawn 1#0. The
   * target is only in range when the whole split is a legal move, the other pawn's steps included.
   */
  @ParameterizedTest(name = "{0}")
  @CsvSource(delimiter = '|', textBlock = """
    the first pawn is 3 away              | 0#0 0/2; 0#1 2/2; 1#0 0/5         | [3, 4]
    the second pawn is 3 away             | 0#0 2/2; 0#1 0/2; 1#0 0/5         | [4, 3]
    either could: the first does          | 0#0 0/2; 0#1 0/3; 1#0 0/5         | [3, 4]
    7 away: that pawn takes every step    | 0#0 2/2; 0#1 0/2; 1#0 0/9         | [0, 7]
    8 away is out of range                | 0#0 2/2; 0#1 0/2; 1#0 0/10        | null
    behind both pawns                     | 0#0 0/6; 0#1 0/7; 1#0 0/5         | null
    a blockade in between                 | 0#0 0/14; 0#1 3/2; 1#1 1/0; 1#0 1/2 | null
    the other pawn's 4 steps are illegal  | 0#0 0/2; 0#1 2/2; 0#2 2/6; 1#0 0/5 | null
    """)
  void find_dividesTheSevenSoThatThePawnIsCaptured(
      String situation, String pawns, String expectedSplit) {
    GameSession session = new GameSession();
    GameState gameState = session.getGameState();
    TestGames.withPlayers(gameState, 4);
    Card seven = TestCards.replaceFirstWithSeven(session.getCardsDeck(), 0);
    TestPawns.place(gameState, pawns);
    MoveRequest request = new MoveRequest();
    request.setPlayerId("0");
    request.setCardId(seven.getUuid());
    request.setPawn1Id(BoardNotation.pawnId("0#0"));
    request.setPawn2Id(BoardNotation.pawnId("0#1"));
    request.setTargetPawnId(BoardNotation.pawnId("1#0"));

    assertEquals(expectedSplit, Arrays.toString(CapturingSplit.find(gameState, request)));
  }
}
