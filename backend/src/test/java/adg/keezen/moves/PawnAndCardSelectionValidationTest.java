package adg.keezen.moves;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import adg.util.PawnAndCardSelectionValidation;
import adg.util.SelectionValidation;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveType;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.PositionKey;
import org.junit.jupiter.api.Test;

class PawnAndCardSelectionValidationTest {

  // ── Helpers ──────────────────────────────────────────────────────────────

  private static Pawn pawnInNest(String playerId) {
    return new Pawn(playerId, new PawnId(), new PositionKey(playerId, -1),
        new PositionKey(playerId, -1));
  }

  private static Pawn pawnOnBoard(String playerId, int tileNr) {
    return new Pawn(playerId, new PawnId(), new PositionKey(playerId, tileNr),
        new PositionKey(playerId, -1));
  }

  /** A pawn owned by {@code playerId} but standing on {@code tileOwner}'s section tile. */
  private static Pawn pawnOnTileOf(String playerId, String tileOwner, int tileNr) {
    return new Pawn(playerId, new PawnId(), new PositionKey(tileOwner, tileNr),
        new PositionKey(playerId, -1));
  }

  private static Card card(int value) {
    return new Card(0, value, 0);
  }

  private static void assertInvalid(Pawn pawn1, Pawn pawn2, Card card) {
    assertFalse(PawnAndCardSelectionValidation.validate(pawn1, pawn2, card).isValid());
  }

  private static void assertClassifiedAs(MoveType type, Pawn pawn1, Pawn pawn2, Card card) {
    SelectionValidation result = PawnAndCardSelectionValidation.validate(pawn1, pawn2, card);
    assertTrue(result.isValid());
    assertEquals(type, result.getMoveType());
  }

  // ── Null guards ───────────────────────────────────────────────────────────

  @Test
  void bothPawnsNull_isInvalid() {
    assertInvalid(null, null, card(5));
  }

  @Test
  void cardNull_isInvalid() {
    assertInvalid(pawnOnBoard("p1", 3), null, null);
  }

  // ── ON_BOARD ──────────────────────────────────────────────────────────────

  @Test
  void pawn1InNest_kingCard_isOnBoard() {
    assertClassifiedAs(MoveType.ON_BOARD, pawnInNest("p1"), null, card(13));
  }

  @Test
  void pawn1InNest_aceCard_isOnBoard() {
    assertClassifiedAs(MoveType.ON_BOARD, pawnInNest("p1"), null, card(1));
  }

  @Test
  void pawn1InNest_regularCard_isInvalid() {
    assertInvalid(pawnInNest("p1"), null, card(5));
  }

  @Test
  void pawn1InNest_sevenCard_noSecondPawn_isInvalid() {
    assertInvalid(pawnInNest("p1"), null, card(7));
  }

  // ── SPLIT ─────────────────────────────────────────────────────────────────

  @Test
  void bothPawnsOnBoard_samePlayer_sevenCard_isSplit() {
    Pawn p1 = pawnOnBoard("p1", 3);
    Pawn p2 = pawnOnBoard("p1", 8);
    assertClassifiedAs(MoveType.SPLIT, p1, p2, card(7));
  }

  @Test
  void bothPawnsOnBoard_differentPlayers_sevenCard_isInvalid() {
    // split requires same player; two pawns selected with no valid split/switch is always invalid
    Pawn p1 = pawnOnBoard("p1", 3);
    Pawn p2 = pawnOnBoard("p2", 8);
    assertInvalid(p1, p2, card(7));
  }

  // ── SWITCH ────────────────────────────────────────────────────────────────

  @Test
  void bothPawnsOnNormalBoard_jackCard_isSwitch() {
    Pawn p1 = pawnOnBoard("p1", 3);
    Pawn p2 = pawnOnBoard("p2", 8);
    assertClassifiedAs(MoveType.SWITCH, p1, p2, card(11));
  }

  @Test
  void pawn2OnItsOwnStartTile_jackCard_isClassifiedAsSwitch() {
    // The gate only classifies the selection structurally. A pawn on its OWN start tile is still
    // a switch-shaped selection; the protection rule ("can't take an opponent off its own start")
    // is enforced downstream in ProcessOnSwitch (see MovingOnSwitchTest.aJackCannotSwitch),
    // which rejects it with a specific reason rather than a bare 400.
    Pawn p1 = pawnOnBoard("p1", 3);
    Pawn p2 = pawnOnBoard("p2", 0); // tile owner == pawn owner == p2
    assertClassifiedAs(MoveType.SWITCH, p1, p2, card(11));
  }

  @Test
  void pawn2OnAnotherPlayersStartTile_jackCard_isSwitch() {
    // a pawn sitting on a DIFFERENT player's start tile (also tile 0) is not protected:
    // e.g. red on blue's start point can be switched. Regression test.
    Pawn p1 = pawnOnBoard("p1", 3);
    Pawn p2 = pawnOnTileOf("p2", "p3", 0); // p2's pawn standing on p3's start tile
    assertClassifiedAs(MoveType.SWITCH, p1, p2, card(11));
  }

  @Test
  void pawn2OnFinishTile_jackCard_isInvalid() {
    // finish tiles are > 15, switch only works on normal board (1-15)
    Pawn p1 = pawnOnBoard("p1", 3);
    Pawn p2 = pawnOnBoard("p2", 16);
    assertInvalid(p1, p2, card(11));
  }

  @Test
  void pawn1OnFinishTile_jackCard_isInvalid() {
    Pawn p1 = pawnOnBoard("p1", 16);
    Pawn p2 = pawnOnBoard("p2", 5);
    assertInvalid(p1, p2, card(11));
  }

  // ── pawn1 null (only pawn2 provided) ─────────────────────────────────────

  @Test
  void pawn1Null_pawn2OnBoard_isInvalid() {
    assertInvalid(null, pawnOnBoard("p1", 5), card(5));
  }

  // ── MOVE ──────────────────────────────────────────────────────────────────

  @Test
  void pawn1OnBoard_regularCard_isMove() {
    assertClassifiedAs(MoveType.MOVE, pawnOnBoard("p1", 5), null, card(5));
  }

  @Test
  void pawn1OnBoard_twoCard_isMove() {
    assertClassifiedAs(MoveType.MOVE, pawnOnBoard("p1", 5), null, card(2));
  }

  // ── fallthrough INVALID ───────────────────────────────────────────────────

  @Test
  void pawn1OnBoard_kingCard_noPawn2_isInvalid() {
    // king is only valid when the pawn is in the nest
    assertInvalid(pawnOnBoard("p1", 5), null, card(13));
  }

  @Test
  void pawn1OnBoard_jackCard_noPawn2_isInvalid() {
    // jack requires a second pawn to switch with
    assertInvalid(pawnOnBoard("p1", 5), null, card(11));
  }

  // ── boundary cases: pin the exact tile thresholds (nest = -1, board = 0..15) ──

  @Test
  void pawn1OnStartTile0_kingCard_isInvalid_notOnBoard() {
    // tile 0 is on the board, not the nest, so King is not an "onto the board" move
    assertInvalid(pawnOnBoard("p1", 0), null, card(13));
  }

  @Test
  void split_pawn1OnStartTile0_isSplit() {
    assertClassifiedAs(MoveType.SPLIT, pawnOnBoard("p1", 0), pawnOnBoard("p1", 5), card(7));
  }

  @Test
  void split_pawn2OnStartTile0_isSplit() {
    assertClassifiedAs(MoveType.SPLIT, pawnOnBoard("p1", 5), pawnOnBoard("p1", 0), card(7));
  }

  @Test
  void switch_pawn1OnStartTile0_isSwitch() {
    assertClassifiedAs(MoveType.SWITCH, pawnOnBoard("p1", 0), pawnOnBoard("p2", 5), card(11));
  }

  @Test
  void switch_pawn1OnLastBoardTile15_isSwitch() {
    assertClassifiedAs(MoveType.SWITCH, pawnOnBoard("p1", 15), pawnOnBoard("p2", 5), card(11));
  }

  @Test
  void switch_pawn2OnStartTile0_isSwitch() {
    assertClassifiedAs(MoveType.SWITCH, pawnOnBoard("p1", 5), pawnOnBoard("p2", 0), card(11));
  }

  @Test
  void switch_pawn2OnLastBoardTile15_isSwitch() {
    assertClassifiedAs(MoveType.SWITCH, pawnOnBoard("p1", 5), pawnOnBoard("p2", 15), card(11));
  }

  @Test
  void move_pawn1OnStartTile0_isMove() {
    assertClassifiedAs(MoveType.MOVE, pawnOnBoard("p1", 0), null, card(5));
  }
}
