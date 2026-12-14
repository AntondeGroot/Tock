package adg.bots;

import static com.adg.openapi.model.TempMessageType.MAKE_MOVE;

import adg.keezen.GameState;
import adg.processing.MoveDispatch;
import adg.processing.legal.LegalMoves.LegalMove;
import adg.processing.legal.LegalMoves;
import com.adg.openapi.model.Card;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The move a computer player makes, planned over its whole hand: the order its cards are played
 * in matters. A Jack kept for last may be forced, under "must play if possible", into a swap that
 * costs a lot, where played now it had a good one.
 *
 * <p>From the position as it stands it tries each card that still has a legal move, plays the
 * best move with it ({@link PositionScore}) on a copy of the game ({@link GameCopy}), and goes on
 * with the cards that are left; when none can move any more, it scores where the pawns ended up.
 * The first move of the order that ends best is the one to make. Without "must play if possible"
 * a player may also stop and forfeit the rest, so stopping counts as an ending too.
 *
 * <p>It assumes the other players do not move meanwhile: it cannot know their cards, and planning
 * their moves as well would grow far too large. So it plans again every turn.
 */
public final class HandPlan {

  private final BotWeights weights;

  public HandPlan(BotWeights weights) {
    this.weights = weights;
  }

  /** The move {@code botId} should make in {@code game} with {@code hand}, or empty to forfeit. */
  public Optional<LegalMove> of(GameState game, String botId, List<Card> hand) {
    List<LegalMove> order = orderOf(game, botId, hand);
    if (order.isEmpty()) return Optional.empty();
    return LegalMoves.of(game, botId, hand).stream()
        .filter(m -> sameMove(m, order.getFirst()))
        .findFirst();
  }

  /**
   * The whole best order: every move the plan would make, in turn, until it stops. Its moves are
   * those of the copies it tried them on — to look at, not to make in the real game.
   */
  public List<LegalMove> orderOf(GameState game, String botId, List<Card> hand) {
    return bestFrom(GameCopy.of(game, botId, hand).getGameState(), botId, hand).moves;
  }

  /**
   * How good {@code hand} is to {@code botId} in {@code game}: the score its best order ends on.
   * The hand need not be the bot's own — what-if hands, such as one with a card swapped for a King
   * a teammate might give, are weighed on a copy all the same.
   */
  public double valueOf(GameState game, String botId, List<Card> hand) {
    return bestFrom(GameCopy.of(game, botId, hand).getGameState(), botId, hand).score;
  }

  /** The best order of moves from here, and the score it ends on. */
  private record Step(List<LegalMove> moves, double score) {}

  private Step bestFrom(GameState game, String botId, List<Card> hand) {
    PositionScore score = scoreFor(game);
    Step best = null;
    for (Card card : hand) {
      Optional<LegalMove> move = bestMoveWith(game, botId, card, score);
      if (move.isEmpty()) continue;
      List<Card> rest = new ArrayList<>(hand);
      rest.remove(card);
      GameState after = GameCopy.of(game, botId, hand).getGameState();
      MoveDispatch.dispatch(after, botId, move.get().toRequest(botId, MAKE_MOVE));
      Step then = rest.isEmpty()
          ? new Step(List.of(), score.of(Positions.of(after), botId))
          : bestFrom(after, botId, rest);
      if (best == null || then.score > best.score) {
        List<LegalMove> moves = new ArrayList<>();
        moves.add(move.get());
        moves.addAll(then.moves);
        best = new Step(moves, then.score);
      }
    }
    boolean mayStop = best == null || !game.isMustPlayIfPossible();
    double stopHere = score.of(Positions.of(game), botId);
    return mayStop && (best == null || stopHere > best.score) ? new Step(List.of(), stopHere) : best;
  }

  /** The best move with this one card, by where it leaves the pawns; empty if it has none. */
  private Optional<LegalMove> bestMoveWith(
      GameState game, String botId, Card card, PositionScore score) {
    Positions now = Positions.of(game);
    LegalMove best = null;
    double bestScore = Double.NEGATIVE_INFINITY;
    for (LegalMove move : LegalMoves.of(game, botId, List.of(card))) {
      double moveScore = score.of(now.after(move.checked()), botId);
      if (moveScore > bestScore) {
        best = move;
        bestScore = moveScore;
      }
    }
    return Optional.ofNullable(best);
  }

  private PositionScore scoreFor(GameState game) {
    return new PositionScore(new StepsToGo(game), new Track(game), weights, game::teammateOf,
        game.isExactMoveRequired());
  }

  /** The same move, though found in another copy of the game: same card, pawns and steps. */
  private static boolean sameMove(LegalMove a, LegalMove b) {
    return a.card().getUuid().equals(b.card().getUuid())
        && a.pawn1().getPawnId().equals(b.pawn1().getPawnId())
        && Objects.equals(
            a.pawn2() == null ? null : a.pawn2().getPawnId(),
            b.pawn2() == null ? null : b.pawn2().getPawnId())
        && a.stepsPawn1() == b.stepsPawn1()
        && a.stepsPawn2() == b.stepsPawn2();
  }
}
