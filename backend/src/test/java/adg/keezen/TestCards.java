package adg.keezen;

import com.adg.openapi.model.Card;
import java.util.Random;

/**
 * Cards put in a player's hand for a test. {@link #add} makes the hand one card bigger; the
 * {@code replaceFirstWith…} methods swap the first card, so the hand keeps its size — for a test
 * that counts the cards left after playing.
 */
public final class TestCards {

  private static final int ACE = 1;
  private static final int SEVEN = 7;
  private static final int JACK = 11;
  private static final int KING = 13;
  /** The id every test card gets, but the Seven. */
  private static final int TEST_CARD_ID = 999;

  private TestCards() {}

  /** Add a card of {@code value} to the hand of player {@code playerNr}. */
  public static Card add(CardsDeckInterface cardsDeck, int playerNr, int value) {
    Card card = card(value, TEST_CARD_ID);
    cardsDeck.setPlayerCard(String.valueOf(playerNr), card);
    return card;
  }

  public static Card replaceFirstWithAce(CardsDeckInterface cardsDeck, int playerNr) {
    return replaceFirst(cardsDeck, playerNr, card(ACE, TEST_CARD_ID));
  }

  public static Card replaceFirstWithKing(CardsDeckInterface cardsDeck, int playerNr) {
    return replaceFirst(cardsDeck, playerNr, card(KING, TEST_CARD_ID));
  }

  public static Card replaceFirstWithJack(CardsDeckInterface cardsDeck, int playerNr) {
    return replaceFirst(cardsDeck, playerNr, card(JACK, TEST_CARD_ID));
  }

  /**
   * A Seven with an id of its own. A split adds a copy of the Seven to the hand and plays both, and
   * a card is found by its id alone: with the 999 of the other test cards, a split could pick up
   * one of those instead.
   */
  public static Card replaceFirstWithSeven(CardsDeckInterface cardsDeck, int playerNr) {
    return replaceFirst(cardsDeck, playerNr, card(SEVEN, new Random().nextInt()));
  }

  private static Card replaceFirst(CardsDeckInterface cardsDeck, int playerNr, Card card) {
    cardsDeck.giveCardToPlayerForTesting(String.valueOf(playerNr), card);
    return card;
  }

  private static Card card(int value, int id) {
    return new Card().suit(0).value(value).uuid(id);
  }
}
