package adg.bots;

import adg.keezen.GameState;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.PositionKey;

/**
 * How far a pawn still has to go: the steps to its first finish tile, along the route its pawns
 * take — out from its start tile, through every section in seat order, and into its own finish
 * lane from the section before its own. A computer player measures progress by it.
 *
 * <p>A pawn in the nest has one step more to go than one on the start tile: it still has to come
 * out. In the finish lane the count goes on below zero, so a pawn deeper in the lane has less to
 * go than one just inside it. Stepping back 4 from the start tile lands 4 short of the lane, the
 * best start a pawn can have — and it shows here as only 4 steps to go.
 */
public final class StepsToGo {

  private static final int FIRST_FINISH_TILE = 16;

  private final Track track;

  public StepsToGo(GameState gameState) {
    this.track = new Track(gameState);
  }

  public int of(Pawn pawn) {
    return of(pawn.getPlayerId(), pawn.getCurrentTileId());
  }

  /** The steps a pawn of {@code ownerId} on {@code tile} still has to go. */
  public int of(String ownerId, PositionKey tile) {
    int fullRound = track.length(ownerId);
    if (tile.getTileNr() < 0) return fullRound + 1;
    if (tile.getTileNr() >= FIRST_FINISH_TILE) return FIRST_FINISH_TILE - tile.getTileNr();
    return fullRound - track.stepsForward(new PositionKey(ownerId, 0), tile);
  }
}
