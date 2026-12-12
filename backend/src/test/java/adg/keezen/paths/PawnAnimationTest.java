package adg.keezen.paths;

import static adg.keezen.BoardNotation.path;
import static adg.keezen.BoardNotation.pawnId;
import static adg.keezen.BoardNotation.tile;
import static com.adg.openapi.model.MoveResult.CAN_MAKE_MOVE;
import static org.junit.jupiter.api.Assertions.assertEquals;

import adg.keezen.CardsDeckInterface;
import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.keezen.TestCards;
import adg.keezen.TestGames;
import adg.keezen.TestMoves;
import adg.keezen.TestPawns;
import adg.processing.ProcessOnMove;
import adg.processing.ProcessOnSwitch;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveRequest;
import com.adg.openapi.model.MoveResponse;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.PositionKey;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * The path a move's response gives for the animation: where the pawn starts, each corner it walks
 * around (tiles 1, 7, 13 and 15 of a section) or turns back at, and where it lands. Pawns are
 * "player#pawn", tiles "section/tile", paths the tiles in order.
 */
public class PawnAnimationTest {

  private MoveResponse moveResponse = new MoveResponse();

  private GameState gameState;
  private CardsDeckInterface cardsDeck;

  @BeforeEach
  void setUp() {
    GameSession engine = new GameSession();
    gameState = engine.getGameState();
    cardsDeck = engine.getCardsDeck();

    TestGames.withPlayers(gameState, 8);
  }

  @AfterEach
  void tearDown() {
    gameState.tearDown();
    cardsDeck.reset();
  }

  /** One pawn alone on an eight-player board. */
  @ParameterizedTest(name = "{0}")
  @CsvSource({
    "around corner 7,                               0#0, 0/4,    5, 0/4 0/7 0/9",
    "around corner 1,                               0#0, 0/0,    3, 0/0 0/1 0/3",
    "between corners,                               0#0, 0/9,    3, 0/9 0/12",
    "around corner 13 into the next section,        2#0, 0/11,   6, 0/11 0/13 0/15 1/1",
    "on past corner 1 of the next section,          2#0, 0/12,   8, 0/12 0/13 0/15 1/1 1/4",
    "around every corner,                           2#0, 0/0,   19, 0/0 0/1 0/7 0/13 0/15 1/1 1/3",
    "into the finish and back from its end,         1#0, 0/15,   5, 0/15 1/19 1/18",
    "backward out of the finish over 13 and 7,      1#0, 1/16, -12, 1/16 0/15 0/13 0/7 0/4",
    "backward over corners 13 and 7,                0#0, 0/14,  -8, 0/14 0/13 0/7 0/6",
    "backward over corner 7,                        0#0, 0/8,   -4, 0/8 0/7 0/4",
  })
  void aMovesPath_marksEveryCornerItWalksAround(String situation, String mover, String from,
      int steps, String expectedPath) {
    Pawn pawn = placedMover(mover, from);

    ProcessOnMove.process(gameState, TestMoves.move(pawn, cardFor(pawn, steps)), moveResponse);

    assertEquals(CAN_MAKE_MOVE, moveResponse.getResult());
    assertEquals(path(expectedPath), moveResponse.getMovePawn1());
  }

  /** On a three-player board, with other pawns of the same player in the way. */
  @ParameterizedTest(name = "{0}")
  @CsvSource({
    "on into the next section past an own pawn on a start tile, 1#1, 2/12, 8, 1#2@0/0,"
        + " 2/12 2/13 2/15 0/1 0/4",
    "turning back before a full first finish tile, 1#2, 0/12, 8, 1#1@1/16,"
        + " 0/12 0/13 0/15 0/13 0/10",
    "bouncing between own pawns in the finish (3 steps), 1#1, 1/17, 3, 1#2@1/19 1#3@1/16,"
        + " 1/17 1/18 1/17 1/18",
    "bouncing between own pawns in the finish (9 steps), 1#1, 1/17, 9, 1#2@1/19 1#3@1/16,"
        + " 1/17 1/18 1/17 1/18 1/17 1/18 1/17 1/18 1/17 1/18",
  })
  void aMovesPath_amongOwnPawns(String situation, String mover, String from, int steps,
      String others, String expectedPath) {
    onAThreePlayerBoard();
    placeAll(others);
    Pawn pawn = placedMover(mover, from);

    ProcessOnMove.process(gameState, TestMoves.move(pawn, cardFor(pawn, steps)), moveResponse);

    assertEquals(CAN_MAKE_MOVE, moveResponse.getResult());
    assertEquals(path(expectedPath), moveResponse.getMovePawn1());
  }

  /** The board's own ping-pong walk in the finish lane, for pawn 1#1 on (1,17). */
  @ParameterizedTest(name = "{0}")
  @CsvSource({
    "9 steps between own pawns on 16 and 19,   9, 1#2@1/19 1#3@1/16,"
        + " 1/17 1/18 1/17 1/18 1/17 1/18 1/17 1/18 1/17 1/18",
    "4 steps back between own pawns,          -4, 1#2@1/19 1#3@1/16, 1/17 1/18 1/17 1/18 1/17",
    "6 steps between an own pawn and the end,  6, 1#3@1/16,          1/17 1/19 1/17 1/19",
    "5 steps between an own pawn and the end,  5, 1#3@1/16,          1/17 1/19 1/17 1/18",
    "4 steps back between an own pawn and the end, -4, 1#3@1/16,     1/17 1/19 1/17",
  })
  void thePingPongWalk_inTheFinish(String situation, int steps, String others,
      String expectedPath) {
    onAThreePlayerBoard();
    placeAll(others);
    Pawn pawn = TestPawns.place(gameState, pawnId("1#1"), tile("1/17"));

    List<PositionKey> walk = gameState.board().pingpongMove(pawn, pawn.getCurrentTileId(), steps);

    assertEquals(path(expectedPath), walk);
  }

  @Test
  void aSwitch_showsBothPawnsTradingPlaces() {
    onAThreePlayerBoard();
    Card jack = TestCards.replaceFirstWithJack(cardsDeck, 0);
    PositionKey tile1 = new PositionKey("2", 12);
    PositionKey tile2 = new PositionKey("0", 5);
    Pawn pawn1 = TestPawns.place(gameState, new PawnId("0", 1), tile1);
    Pawn pawn2 = TestPawns.place(gameState, new PawnId("1", 2), tile2);

    MoveRequest moveMessage = TestMoves.switchPawns(pawn1, pawn2, jack);
    ProcessOnSwitch.process(gameState, moveMessage, moveResponse);

    assertEquals(CAN_MAKE_MOVE, moveResponse.getResult());
    assertEquals(List.of(tile1, tile2), moveResponse.getMovePawn1());
    assertEquals(List.of(tile2, tile1), moveResponse.getMovePawn2());
  }

  private void onAThreePlayerBoard() {
    gameState.tearDown();
    TestGames.withPlayers(gameState, 3);
  }

  private Pawn placedMover(String mover, String from) {
    return TestPawns.place(gameState, pawnId(mover), tile(from));
  }

  private Card cardFor(Pawn pawn, int steps) {
    return TestCards.add(cardsDeck, Integer.parseInt(pawn.getPlayerId()), steps);
  }

  /** "1#2@1/19 1#3@1/16": put each of those pawns on its tile. */
  private void placeAll(String pawnsAtTiles) {
    for (String pawnAtTile : pawnsAtTiles.trim().split("\\s+")) {
      String[] parts = pawnAtTile.split("@");
      TestPawns.place(gameState, pawnId(parts[0]), tile(parts[1]));
    }
  }
}
