package adg.keezen;

import adg.processing.ProcessOnMove;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveResponse;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.PositionKey;
import java.util.Random;

/** Turns played for a test that only needs them done, not what they did. */
public final class TestTurns {

  private static final int FIVE = 5;

  private TestTurns() {}

  /**
   * Play a turn for {@code playerId} that is always allowed: their pawn 0 is put on tile 1 of their
   * own section, their first card is swapped for a Five, and that pawn moves five steps.
   */
  public static void playATurn(GameState gameState, CardsDeckInterface cardsDeck, String playerId) {
    Pawn pawn = TestPawns.firstPawnOn(gameState, playerId, new PositionKey(playerId, 1));
    Card five = new Card().suit(0).value(FIVE).uuid(new Random().nextInt());
    cardsDeck.giveCardToPlayerForTesting(playerId, five);
    ProcessOnMove.process(gameState, TestMoves.move(pawn, five), new MoveResponse());
  }

  /** Play a turn for {@code playerId} for every card in their hand. */
  public static void playRemainingCards(
      GameState gameState, CardsDeckInterface cardsDeck, String playerId) {
    int nrCards = cardsDeck.getCardsForPlayer(playerId).size();
    for (int i = 0; i < nrCards; i++) {
      playATurn(gameState, cardsDeck, playerId);
    }
  }
}
