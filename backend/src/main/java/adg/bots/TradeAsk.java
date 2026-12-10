package adg.bots;

import adg.keezen.GameState;
import com.adg.openapi.model.Card;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Whether a bot asks its teammate for a King or Ace (the team card trade), and which card it gives
 * in return. It asks when it can do nothing without one: every pawn of its own in the nest, and no
 * King or Ace in hand — provided the game lets it ask now, before its first card of the round. It
 * gives the card it would miss least: the one whose swap for a King leaves the best hand, by its
 * {@link HandPlan}.
 */
public final class TradeAsk {

  private static final int ACE = 1;
  private static final int KING = 13;
  /** A stand-in for the King the teammate would give: not a card of anyone's hand. */
  private static final Card A_KING = new Card().suit(0).value(KING).uuid(-1);

  private final HandPlan handPlan;

  public TradeAsk(HandPlan handPlan) {
    this.handPlan = handPlan;
  }

  /** The card {@code botId} offers in asking its teammate, or empty if it does not ask. */
  public Optional<Card> offerFor(GameState game, String botId, List<Card> hand) {
    boolean hasKingOrAce = hand.stream().anyMatch(c -> c.getValue() == ACE || c.getValue() == KING);
    boolean allInNest = game.getPawns().stream()
        .filter(p -> p.getPlayerId().equals(botId))
        .allMatch(p -> p.getCurrentTileId().getTileNr() < 0);
    if (hasKingOrAce || !allInNest || !game.canRequestTrade(botId)) return Optional.empty();
    return hand.stream()
        .max(Comparator.comparingDouble(given -> valueWithKingFor(game, botId, hand, given)));
  }

  /** How good the hand would be with {@code given} swapped for a King. */
  private double valueWithKingFor(GameState game, String botId, List<Card> hand, Card given) {
    List<Card> after = new ArrayList<>(hand);
    after.remove(given);
    after.add(A_KING);
    return handPlan.valueOf(game, botId, after);
  }
}
