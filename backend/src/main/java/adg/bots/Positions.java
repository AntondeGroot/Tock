package adg.bots;

import adg.keezen.GameState;
import com.adg.openapi.model.MoveResponse;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.PositionKey;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Where every pawn stands: the part of a game a computer player weighs. A snapshot, apart from the
 * game itself, so the bot can weigh where a move would leave the pawns without making it.
 */
public record Positions(Map<PawnId, PositionKey> tiles) {

  public Positions {
    tiles = Map.copyOf(tiles);
  }

  /** Where the pawns stand in {@code gameState} now. */
  public static Positions of(GameState gameState) {
    Map<PawnId, PositionKey> tiles = new LinkedHashMap<>();
    gameState.getPawns().forEach(p -> tiles.put(p.getPawnId(), p.getCurrentTileId()));
    return new Positions(tiles);
  }

  /**
   * These positions as a checked move would leave them: from its CHECK_MOVE response, which walks
   * each pawn it moves — and each it sends home — along a path, ending where it lands. The game
   * itself is not touched: the move was only checked.
   */
  public Positions after(MoveResponse checked) {
    Positions result = this;
    result = result.movedAlong(checked.getPawn1(), checked.getMovePawn1());
    result = result.movedAlong(checked.getPawn2(), checked.getMovePawn2());
    result = result.movedAlong(checked.getPawnKilledByPawn1(), checked.getMovePawnKilledByPawn1());
    result = result.movedAlong(checked.getPawnKilledByPawn2(), checked.getMovePawnKilledByPawn2());
    return result;
  }

  private Positions movedAlong(Pawn pawn, List<PositionKey> path) {
    return pawn == null || path == null || path.isEmpty()
        ? this
        : with(pawn.getPawnId(), path.getLast());
  }

  /** These positions with {@code pawn} on {@code tile} instead: these themselves unchanged. */
  public Positions with(PawnId pawn, PositionKey tile) {
    Map<PawnId, PositionKey> moved = new LinkedHashMap<>(tiles);
    moved.put(pawn, tile);
    return new Positions(moved);
  }
}
