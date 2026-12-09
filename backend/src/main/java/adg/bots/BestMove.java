package adg.bots;

import static com.adg.openapi.model.MoveResult.CAN_MAKE_MOVE;
import static com.adg.openapi.model.TempMessageType.CHECK_MOVE;

import adg.keezen.GameState;
import adg.processing.LegalMoves;
import adg.processing.LegalMoves.LegalMove;
import adg.processing.MoveDispatch;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveResponse;
import java.util.List;
import java.util.Optional;

/**
 * The move a computer player makes: of every legal move with its hand, the one that leaves the
 * best position by {@link PositionScore}. Each move is only checked to see where it would leave
 * the pawns; the game is not touched.
 */
public final class BestMove {

  private final GameState gameState;
  private final PositionScore score;

  public BestMove(GameState gameState, BotWeights weights) {
    this.gameState = gameState;
    this.score = new PositionScore(
        new StepsToGo(gameState), new Track(gameState), weights, gameState::teammateOf);
  }

  /** The best move for {@code botId} with {@code hand}, or empty when it has none to make. */
  public Optional<LegalMove> of(String botId, List<Card> hand) {
    Positions now = Positions.of(gameState);
    LegalMove best = null;
    double bestScore = Double.NEGATIVE_INFINITY;
    for (LegalMove move : LegalMoves.of(gameState, botId, hand)) {
      MoveResponse checked =
          MoveDispatch.dispatch(gameState, botId, move.toRequest(botId, CHECK_MOVE));
      if (checked == null || !CAN_MAKE_MOVE.equals(checked.getResult())) continue;
      double moveScore = score.of(now.after(checked), botId);
      if (moveScore > bestScore) {
        best = move;
        bestScore = moveScore;
      }
    }
    return Optional.ofNullable(best);
  }
}
