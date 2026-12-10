package adg.bots;

import static adg.keezen.UnitTests.GameStateUtil.placePawnOnBoard;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import adg.keezen.GameSession;
import adg.keezen.GameState;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.Player;
import com.adg.openapi.model.PositionKey;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@link TradeAnswer}: what a bot gives its teammate who asks for a King or Ace. A team game of
 * four; player 2 is the bot, asked by its teammate, player 0.
 */
class TradeAnswerTest {

  private GameSession engine;
  private GameState gameState;

  @BeforeEach
  void setUp() {
    engine = new GameSession();
    gameState = engine.getGameState();
    gameState.setTeamPlay(true);
    for (int i = 0; i < 4; i++) gameState.addPlayer(new Player(String.valueOf(i), "p" + i));
    gameState.start(false);
  }

  @AfterEach
  void tearDown() {
    gameState.tearDown();
    engine.getCardsDeck().reset();
  }

  // A bot gives a King or Ace it can spare. Holding both, it keeps one for its own pawns waiting
  // in the nest, and gives the other. Holding only a King but with no pawn left in its nest, it
  // has no use for the King, so it gives that.
  @Test
  void aBotGivesAKingOrAceItCanSpare_becauseItKeepsAnother_orHasNoPawnInItsNest() {
    List<Card> kingAceAndFive = List.of(card(1, 13), card(2, 1), card(3, 5));
    Optional<Card> given = TradeAnswer.of(gameState, "2", kingAceAndFive, "0");
    assertTrue(given.isPresent() && Set.of(1, 13).contains(given.get().getValue()), "" + given);

    for (int nr = 0; nr < 4; nr++) {
      placePawnOnBoard(gameState, new PawnId("2", nr), new PositionKey("2", 2 + nr));
    }
    Optional<Card> allOut = TradeAnswer.of(gameState, "2", List.of(card(1, 13), card(3, 5)), "0");
    assertTrue(allOut.isPresent() && allOut.get().getValue() == 13, "" + allOut);
  }

  // The Ace is also a 1-step card. So when the asker, player 0, has a pawn one step from its
  // finish lane — or one step behind player 1's pawn, which it would send home — the bot, able to
  // spare either, gives the Ace. With neither, it gives the King and keeps the Ace itself.
  @Test
  void whenOneStepWouldDoTheAskerMuchGood_aBotGivesTheAce_otherwiseTheKing() {
    List<Card> kingAceAndFive = List.of(card(1, 13), card(2, 1), card(3, 5));
    PawnId askers = new PawnId("0", 0);

    placePawnOnBoard(gameState, askers, new PositionKey("3", 15));
    assertEquals(1, TradeAnswer.of(gameState, "2", kingAceAndFive, "0").orElseThrow().getValue());

    placePawnOnBoard(gameState, askers, new PositionKey("0", 5));
    placePawnOnBoard(gameState, new PawnId("1", 0), new PositionKey("0", 6));
    assertEquals(1, TradeAnswer.of(gameState, "2", kingAceAndFive, "0").orElseThrow().getValue());

    placePawnOnBoard(gameState, new PawnId("1", 0), new PositionKey("0", 9));
    assertEquals(13, TradeAnswer.of(gameState, "2", kingAceAndFive, "0").orElseThrow().getValue());
  }

  // A bot never gives away the card it needs itself. With its pawns still in the nest and only
  // one King or Ace — the only way to bring one out — it declines. That holds even when the asker
  // is one step from their finish lane and an Ace would serve them well.
  @Test
  void aBotDeclines_whenItNeedsItsOnlyKingOrAceForItsOwnPawnsInTheNest() {
    assertTrue(TradeAnswer.of(gameState, "2", List.of(card(1, 13), card(3, 5)), "0").isEmpty());

    placePawnOnBoard(gameState, new PawnId("0", 0), new PositionKey("3", 15));
    assertTrue(TradeAnswer.of(gameState, "2", List.of(card(2, 1), card(3, 5)), "0").isEmpty());
  }

  // A bot without a King or Ace has nothing to give, so it declines — however freely it could
  // have spared one, with all its pawns out of the nest, and however much one would help the
  // asker, one step from their finish lane.
  @Test
  void aBotWithoutAKingOrAce_declines() {
    for (int nr = 0; nr < 4; nr++) {
      placePawnOnBoard(gameState, new PawnId("2", nr), new PositionKey("2", 2 + nr));
    }
    placePawnOnBoard(gameState, new PawnId("0", 0), new PositionKey("3", 15));

    List<Card> noKingOrAce = List.of(card(1, 5), card(2, 12), card(3, 7));
    assertTrue(TradeAnswer.of(gameState, "2", noKingOrAce, "0").isEmpty());
  }

  private static Card card(int uuid, int value) {
    return new Card().suit(0).value(value).uuid(uuid);
  }
}
