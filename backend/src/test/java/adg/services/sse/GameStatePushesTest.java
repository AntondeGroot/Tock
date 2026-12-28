package adg.services.sse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.keezen.TestCards;
import adg.keezen.TestPawns;
import com.adg.openapi.model.Player;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GameStatePushesTest {

  /** A started two-player game, with the exact-move option set as given. */
  private static GameSession startedGame(boolean exactMoveRequired) {
    GameSession session = new GameSession();
    GameState gs = session.getGameState();
    gs.setExactMoveRequired(exactMoveRequired);
    gs.addPlayer(new Player("0", "0"));
    gs.addPlayer(new Player("1", "1"));
    gs.start(false);
    return session;
  }

  /**
   * The game rules in the client explain what happens at a blocked start tile or the end of the
   * finish, and that answer flips with the exact-move option: a pawn turns around, or the move is
   * refused. The push is the only way the client learns which game it is in, so it must carry the
   * option — every player's push, not only the one whose turn it is.
   */
  @Test
  void forPlayer_tellsEveryPlayerWhetherExactMovesAreRequired() {
    GameSession exact = startedGame(true);
    assertTrue(GameStatePushes.forPlayer(exact, "0", false).isExactMoveRequired(), "player on turn");
    assertTrue(GameStatePushes.forPlayer(exact, "1", false).isExactMoveRequired(), "player waiting");

    GameSession bouncing = startedGame(false);
    assertFalse(GameStatePushes.forPlayer(bouncing, "0", false).isExactMoveRequired());
  }

  /**
   * Whether player 0 has anything to play, which decides whether the client offers "Play card".
   * It is not the opposite of being allowed to forfeit: without the must-play option you may do
   * both, and a pawn in the finish never has to move but certainly may.
   */
  @ParameterizedTest(name = "{0}")
  @CsvSource(delimiter = '|', textBlock = """
    a 5 with every pawn in the nest           |  5 |          | false
    a king brings a pawn out                  | 13 |          | true
    a 5 for a pawn on the board               |  5 | 0#0 0/5  | true
    a 2 for the only pawn out, in the finish  |  2 | 0#0 0/16 | true
    """)
  void forPlayer_tellsWhetherThePlayerOnTurnCanPlayACard(
      String situation, int cardValue, String pawns, boolean canPlayCard) {
    GameSession session = startedGame(false);
    session.getCardsDeck().getCardsForPlayer("0").clear();
    TestCards.add(session.getCardsDeck(), 0, cardValue);
    TestPawns.place(session.getGameState(), pawns);

    assertEquals(canPlayCard, GameStatePushes.forPlayer(session, "0", false).isCanPlayCard());
  }
}
