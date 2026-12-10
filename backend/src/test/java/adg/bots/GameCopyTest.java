package adg.bots;

import static adg.keezen.UnitTests.GameStateUtil.createGame_With_NPlayers;
import static adg.keezen.UnitTests.GameStateUtil.placePawnOnBoard;
import static com.adg.openapi.model.MoveResult.CAN_MAKE_MOVE;
import static com.adg.openapi.model.TempMessageType.MAKE_MOVE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.processing.LegalMoves;
import adg.processing.LegalMoves.LegalMove;
import adg.processing.MoveDispatch;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.Player;
import com.adg.openapi.model.PositionKey;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * {@link GameCopy}: a scratch game a computer player tries moves on, to plan the order of its
 * hand, without touching the real game.
 */
class GameCopyTest {

  // To plan ahead, the bot plays its cards one after another on a copy of the game. The copy must
  // be the same game — the same seats and teams, the same options, every pawn where it stands, the
  // bot's hand and its turn — and making a move on it must leave the real game exactly as it was.
  @Test
  void aCopy_isTheSameGame_andAMoveMadeOnItLeavesTheRealGameAlone() {
    GameSession realSession = new GameSession();
    GameState real = realSession.getGameState();
    real.setTeamPlay(true);
    real.setExactMoveRequired(true);
    real.setMustPlayIfPossible(true);
    createGame_With_NPlayers(real, 4);
    placePawnOnBoard(real, new PawnId("0", 0), new PositionKey("0", 5));
    placePawnOnBoard(real, new PawnId("2", 1), new PositionKey("3", 9));
    List<Card> hand = List.of(new Card().suit(0).value(8).uuid(1));
    Positions realBefore = Positions.of(real);

    GameState copy = GameCopy.of(real, "0", hand).getGameState();

    assertEquals(realBefore, Positions.of(copy));
    assertEquals(seats(real), seats(copy));
    assertEquals("2", copy.teammateOf("0"));
    assertEquals(true, copy.isExactMoveRequired());
    assertEquals(true, copy.isMustPlayIfPossible());
    assertEquals("0", copy.getPlayerIdTurn());

    LegalMove eight = LegalMoves.of(copy, "0", hand).getFirst();
    assertEquals(CAN_MAKE_MOVE,
        MoveDispatch.dispatch(copy, "0", eight.toRequest("0", MAKE_MOVE)).getResult());
    assertNotEquals(realBefore, Positions.of(copy));
    assertEquals(realBefore, Positions.of(real));
  }

  // The copy must refuse what the real game refuses, or the bot would plan with moves it cannot
  // make. Two options decide it here. With exact moves, player 0's 9 cannot take either pawn past
  // the last finish tile — the one 2 short of the lane, or the one on its first tile — and with
  // "cannot move out of the finish lane" its 4 cannot walk the second back out: only the 4 with
  // the first pawn is left. With both options off, a 9 bounces back off the end of the lane and
  // the 4 may walk out, so all four moves are fine — the copy refuses because it took the options
  // over, not because it happens to.
  @Test
  void aCopy_refusesWhatTheRealGameRefuses_underTheSameOptions() {
    for (boolean optionsOn : List.of(true, false)) {
      GameSession realSession = new GameSession();
      GameState real = realSession.getGameState();
      real.setExactMoveRequired(optionsOn);
      real.setCannotMoveOutOfFinish(optionsOn);
      createGame_With_NPlayers(real, 4);
      placePawnOnBoard(real, new PawnId("0", 0), new PositionKey("3", 14));
      placePawnOnBoard(real, new PawnId("0", 1), new PositionKey("0", 16));
      List<Card> hand =
          List.of(new Card().suit(0).value(9).uuid(1), new Card().suit(0).value(4).uuid(2));
      realSession.getCardsDeck().setHandForTesting("0", hand);

      GameState copy = GameCopy.of(real, "0", hand).getGameState();

      assertEquals(described(LegalMoves.of(real, "0", hand)),
          described(LegalMoves.of(copy, "0", hand)));
      assertEquals(optionsOn ? 1 : 4, LegalMoves.of(copy, "0", hand).size(),
          "options " + (optionsOn ? "on" : "off") + ": " + described(LegalMoves.of(copy, "0", hand)));
    }
  }

  /** Each move as "card value: pawn number by steps", in the order they are found. */
  private static List<String> described(List<LegalMove> moves) {
    return moves.stream()
        .map(m -> m.card().getValue() + ": pawn " + m.pawn1().getPawnId().getPawnNr() + " by "
            + m.stepsPawn1())
        .toList();
  }

  private static Map<String, Integer> seats(GameState game) {
    return game.getPlayers().stream().collect(Collectors.toMap(Player::getId, Player::getPlayerInt));
  }
}
