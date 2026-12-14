package adg.keezen;

import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.PositionKey;

/** Pawns put where a test needs them, without any of the rules of a move. */
public final class TestPawns {

  private static final int FINISH_FIRST_TILE = 16;
  private static final int PAWNS_PER_PLAYER = 4;

  private TestPawns() {}

  /** Put pawn 0 of {@code playerId} on {@code tile}. */
  public static Pawn firstPawnOn(GameState gameState, String playerId, PositionKey tile) {
    return place(gameState, new Pawn(playerId, new PawnId(playerId, 0), tile,
        new PositionKey(playerId, -1)));
  }

  /** Put the pawn {@code pawnId} on {@code tile}. */
  public static Pawn place(GameState gameState, PawnId pawnId, PositionKey tile) {
    String playerId = pawnId.getPlayerId();
    PositionKey nestTile = new PositionKey(playerId, -pawnId.getPawnNr() - 1);
    return place(gameState, new Pawn(playerId, pawnId, tile, nestTile));
  }

  /**
   * "0#0 0/12; 1#0 1/0": put each pawn on its tile, in {@link BoardNotation}. Empty (null) places
   * nothing.
   */
  public static void place(GameState gameState, String pawnsOnTiles) {
    if (pawnsOnTiles == null) {
      return;
    }
    for (String pawnOnTile : pawnsOnTiles.split(";")) {
      String[] parts = pawnOnTile.trim().split(" ");
      place(gameState, BoardNotation.pawnId(parts[0]), BoardNotation.tile(parts[1]));
    }
  }

  /** Put {@code pawn} on its current tile. */
  public static Pawn place(GameState gameState, Pawn pawn) {
    gameState.movePawn(pawn);
    return pawn;
  }

  /** Put all four pawns of {@code playerId} in their finish: that player has won. */
  public static void fillFinish(GameState gameState, String playerId) {
    for (int pawnNr = 0; pawnNr < PAWNS_PER_PLAYER; pawnNr++) {
      place(gameState, new PawnId(playerId, pawnNr),
          new PositionKey(playerId, FINISH_FIRST_TILE + pawnNr));
    }
  }
}
