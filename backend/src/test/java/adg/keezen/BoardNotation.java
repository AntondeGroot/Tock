package adg.keezen;

import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.PositionKey;
import java.util.Arrays;
import java.util.List;

/**
 * A short way to write pawns and tiles in a table of test cases: "0#1" for pawn 1 of player 0,
 * "7/11" for tile 11 of section 7, and "0/4 0/7 0/9" for a path through those tiles.
 */
public final class BoardNotation {

  private BoardNotation() {}

  /** "0#1": pawn 1 of player 0. */
  public static PawnId pawnId(String text) {
    String[] parts = text.split("#");
    return new PawnId(parts[0], Integer.parseInt(parts[1]));
  }

  /** "7/11": tile 11 of section 7. */
  public static PositionKey tile(String text) {
    String[] parts = text.split("/");
    return new PositionKey(parts[0], Integer.parseInt(parts[1]));
  }

  /** "0/4 0/7 0/9": the tiles of a path, in order. */
  public static List<PositionKey> path(String text) {
    return Arrays.stream(text.trim().split("\\s+")).map(BoardNotation::tile).toList();
  }
}
