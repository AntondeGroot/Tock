package adg.processing.legal;

import adg.keezen.GameSession;
import adg.keezen.GameState;
import com.adg.openapi.model.Card;
import java.util.List;

/**
 * A forfeit as the server takes it, whoever sends it: a player through the cards endpoint, or a
 * computer player. Only the player on turn may forfeit, and under "must play if possible" not
 * while they have a move that rule counts — until its safety timeout has passed.
 */
public final class ForfeitDispatch {

  private ForfeitDispatch() {}

  /** What became of a forfeit. */
  public enum Outcome {
    /** The game has not started, or it is not this player's turn. */
    NOT_ON_TURN,
    /** "Must play if possible" holds them to a move they have. */
    MUST_PLAY,
    /** Their hand is thrown in and the turn passes on. */
    FORFEITED
  }

  public static Outcome forfeit(GameSession session, String playerId) {
    GameState gameState = session.getGameState();
    if (!gameState.hasStarted() || !gameState.getPlayerIdTurn().equals(playerId)) {
      return Outcome.NOT_ON_TURN;
    }
    if (gameState.isMustPlayIfPossible()) {
      List<Card> hand = session.getCardsDeck().getCardsForPlayer(playerId);
      List<Card> safeHand = hand != null ? hand : List.of();
      if (MoveAvailabilityChecker.hasAvailableMove(gameState, playerId, safeHand)
          && !gameState.mustPlayTimeoutElapsed()) {
        gameState.recordMustPlayBlocked();
        return Outcome.MUST_PLAY;
      }
    }
    gameState.processOnForfeit(playerId);
    session.setLastMoveResponse(null);
    return Outcome.FORFEITED;
  }
}
