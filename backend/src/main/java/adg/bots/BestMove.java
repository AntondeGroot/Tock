package adg.bots;


import adg.keezen.GameState;
import adg.processing.legal.LegalMoves.LegalMove;
import adg.processing.legal.LegalMoves;
import com.adg.openapi.model.Card;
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
    this.score = new PositionScore(new StepsToGo(gameState), new Track(gameState), weights,
        gameState::teammateOf, gameState.isExactMoveRequired());
  }

  /** The best move for {@code botId} with {@code hand}, or empty when it has none to make. */
  public Optional<LegalMove> of(String botId, List<Card> hand) {
    Positions now = Positions.of(gameState);
    LegalMove best = null;
    double bestScore = Double.NEGATIVE_INFINITY;
    for (LegalMove move : LegalMoves.of(gameState, botId, hand)) {
      double moveScore = score.of(now.after(move.checked()), botId);
      if (moveScore > bestScore) {
        best = move;
        bestScore = moveScore;
      }
    }
    return Optional.ofNullable(best);
  }
}
