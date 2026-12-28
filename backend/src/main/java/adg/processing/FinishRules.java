package adg.processing;

import adg.keezen.Board;
import adg.keezen.GameState;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.PositionKey;

/** What the rules, with the options of this game, let a pawn in its finish lane do. */
public final class FinishRules {

  private static final int LAST_TILE = 15; // last board tile of a section (before the finish)

  private FinishRules() {}

  /**
   * Whether a pawn in the finish may take these steps (negative: backwards), as far as the finish
   * lane is concerned. A move that ends back on the board can still be refused for what stands
   * there.
   */
  public static boolean allowSteps(GameState gs, Board board, Pawn pawn, int nrSteps) {
    PositionKey tile = pawn.getCurrentTileId();
    if (board.isPawnTightlyClosedIn(pawn, tile)) return false;
    if (forbidLeaving(gs, board, pawn, nrSteps)) return false;
    return !gs.isExactMoveRequired() || !board.moveBouncesOffWall(pawn, tile, nrSteps);
  }

  /**
   * Whether this move would take the pawn back out of the finish, with the option that forbids it
   * enabled. Only the four moves backwards, so it is the only card that can do this — but the test
   * is on where the pawn LANDS, not on the card: a four that bounces off a wall inside the lane
   * never leaves it, and must stay legal.
   */
  static boolean forbidLeaving(GameState gs, Board board, Pawn pawn, int nrSteps) {
    return gs.isCannotMoveOutOfFinish()
        && nrSteps < 0
        && board.moveAndCheckEveryTile(pawn, pawn.getCurrentTileId(), nrSteps).getTileNr()
            <= LAST_TILE;
  }
}
