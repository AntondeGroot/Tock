package adg.keezen.legalmoves;

import static org.junit.jupiter.api.Assertions.assertEquals;

import adg.keezen.CardsDeckInterface;
import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.keezen.TestCards;
import adg.keezen.TestGames;
import adg.keezen.TestPawns;
import adg.processing.legal.LegalMoves;
import adg.processing.legal.StuckPawns;
import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.PositionKey;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** {@link StuckPawns}: the pawns in the finish that no card can move. */
class StuckPawnsTest {

  private static final int FIRST_FINISH_TILE = 16;
  private static final int FINISH_TILES = 4;
  private static final int KING = 13;

  /**
   * A pawn is stuck exactly when the game would refuse it every card there is. Tried for every way
   * the finish can be filled and every combination of the two options that matter there: calling a
   * pawn stuck that can still move would keep a player from a move they are allowed to make.
   */
  @ParameterizedTest(name = "exact moves {0}, cannot leave the finish {1}")
  @CsvSource({"false,false", "false,true", "true,false", "true,true"})
  void aPawnIsStuck_exactlyWhenNoCardCanMoveIt(boolean exactMoves, boolean cannotLeave) {
    for (int filledTiles = 1; filledTiles < 1 << FINISH_TILES; filledTiles++) {
      GameSession session = gameWithFinish(filledTiles, exactMoves, cannotLeave);
      GameState gameState = session.getGameState();

      Set<PawnId> expected = pawnsInFinish(filledTiles);
      expected.removeAll(pawnsSomeCardMoves(gameState, session.getCardsDeck()));

      assertEquals(expected, new HashSet<>(StuckPawns.of(gameState)),
          "finish filled as " + Integer.toBinaryString(filledTiles));
    }
  }

  /** Bit n of {@code filledTiles} puts pawn n on the n-th tile of player 0's finish. */
  private static GameSession gameWithFinish(
      int filledTiles, boolean exactMoves, boolean cannotLeave) {
    GameSession session = new GameSession();
    GameState gameState = session.getGameState();
    TestGames.withPlayers(gameState, 4);
    gameState.setExactMoveRequired(exactMoves);
    gameState.setCannotMoveOutOfFinish(cannotLeave);
    for (PawnId pawn : pawnsInFinish(filledTiles)) {
      TestPawns.place(
          gameState, pawn, new PositionKey("0", FIRST_FINISH_TILE + pawn.getPawnNr()));
    }
    return session;
  }

  private static Set<PawnId> pawnsInFinish(int filledTiles) {
    Set<PawnId> pawns = new HashSet<>();
    for (int n = 0; n < FINISH_TILES; n++) {
      if ((filledTiles & 1 << n) != 0) pawns.add(new PawnId("0", n));
    }
    return pawns;
  }

  /** The pawns that can be the first pawn of a legal move, with any of the cards. */
  private static Set<PawnId> pawnsSomeCardMoves(GameState gameState, CardsDeckInterface deck) {
    Set<PawnId> movable = new HashSet<>();
    for (int value = 1; value <= KING; value++) {
      deck.getCardsForPlayer("0").clear(); // test cards share one id, so one at a time
      var card = TestCards.add(deck, 0, value);
      LegalMoves.of(gameState, "0", List.of(card))
          .forEach(move -> movable.add(move.pawn1().getPawnId()));
    }
    return movable;
  }
}
