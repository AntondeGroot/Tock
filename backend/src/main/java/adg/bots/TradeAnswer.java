package adg.bots;

import adg.keezen.GameState;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.PositionKey;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * What a bot answers when its teammate asks it for a King or Ace (the team card trade): one of
 * those it can spare, or nothing — it declines. It can spare one when it keeps another King or
 * Ace, or has no pawn left in its nest that needs one to come out: a bot never gives away the card
 * it needs itself.
 *
 * <p>Which of the two it gives: the Ace is also a 1-step card, so when the asker has a pawn one
 * step from its finish lane, or one step behind an opponent's pawn it could send home, the Ace is
 * the better gift. Otherwise the bot gives the King, and keeps the Ace for those steps itself.
 */
public final class TradeAnswer {

  private static final int ACE = 1;
  private static final int KING = 13;
  private static final int START_TILE = 0;
  private static final int FIRST_FINISH_TILE = 16;

  private TradeAnswer() {}

  /**
   * The card {@code botId}, holding {@code hand}, gives its teammate {@code askerId}; empty to
   * decline.
   */
  public static Optional<Card> of(GameState game, String botId, List<Card> hand, String askerId) {
    List<Card> kingsAndAces = hand.stream().filter(TradeAnswer::isKingOrAce).toList();
    boolean pawnsInNest = game.getPawns().stream()
        .anyMatch(p -> p.getPlayerId().equals(botId) && p.getCurrentTileId().getTileNr() < 0);
    boolean canSpare = kingsAndAces.size() >= 2 || (!kingsAndAces.isEmpty() && !pawnsInNest);
    if (!canSpare) return Optional.empty();
    int wanted = oneStepCounts(game, askerId, botId) ? ACE : KING;
    return kingsAndAces.stream()
        .filter(c -> c.getValue() == wanted)
        .findFirst()
        .or(() -> Optional.of(kingsAndAces.getFirst()));
  }

  /**
   * Whether one step would do the asker much good: a pawn of theirs one step from its finish lane,
   * or one step behind an opponent's pawn it would send home.
   */
  private static boolean oneStepCounts(GameState game, String askerId, String botId) {
    StepsToGo stepsToGo = new StepsToGo(game);
    Track track = new Track(game);
    for (Pawn pawn : game.getPawns()) {
      PositionKey tile = pawn.getCurrentTileId();
      if (!pawn.getPlayerId().equals(askerId) || !onTrack(tile)) continue;
      if (stepsToGo.of(pawn) == 1) return true;
      for (Pawn other : game.getPawns()) {
        boolean oneAhead = track.stepsForward(tile, other.getCurrentTileId()) == 1;
        if (oneAhead && isOpponentToHit(other, askerId, botId)) return true;
      }
    }
    return false;
  }

  /** An opponent's pawn on the track that a pawn landing on it sends home: not on its own start. */
  private static boolean isOpponentToHit(Pawn pawn, String askerId, String botId) {
    PositionKey tile = pawn.getCurrentTileId();
    boolean opponent = !pawn.getPlayerId().equals(askerId) && !pawn.getPlayerId().equals(botId);
    boolean onOwnStart = Objects.equals(tile.getPlayerId(), pawn.getPlayerId())
        && tile.getTileNr() == START_TILE;
    return opponent && onTrack(tile) && !onOwnStart;
  }

  private static boolean onTrack(PositionKey tile) {
    return tile.getTileNr() >= 0 && tile.getTileNr() < FIRST_FINISH_TILE;
  }

  private static boolean isKingOrAce(Card card) {
    return card.getValue() == ACE || card.getValue() == KING;
  }
}
