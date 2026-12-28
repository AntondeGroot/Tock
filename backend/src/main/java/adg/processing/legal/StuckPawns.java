package adg.processing.legal;

import static adg.util.BoardLogic.isPawnOnFinish;

import adg.keezen.GameState;
import adg.processing.FinishRules;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.PawnId;
import java.util.List;
import java.util.stream.IntStream;

/**
 * The pawns in a finish that no card can move, as the pawns stand now and with the options of this
 * game: there is no point in choosing one, whatever the player holds. A pawn on the board or in the
 * nest is never stuck, since some card can always move it once the way is clear.
 */
public final class StuckPawns {

  /** The steps the cards make: the four goes backwards, and a King and a Jack make none. */
  private static final int[] STEPS_OF_THE_CARDS = {1, 2, 3, -4, 5, 6, 7, 8, 9, 10, 12};
  /** A split Seven can give a pawn any number of steps up to seven, so also a four forwards. */
  private static final int FOUR_OF_A_SPLIT = 4;

  private StuckPawns() {}

  public static List<PawnId> of(GameState gs) {
    return gs.getPawns().stream()
        .filter(pawn -> isPawnOnFinish(pawn) && isStuck(gs, pawn))
        .map(Pawn::getPawnId)
        .toList();
  }

  private static boolean isStuck(GameState gs, Pawn pawn) {
    return IntStream.concat(IntStream.of(STEPS_OF_THE_CARDS), IntStream.of(FOUR_OF_A_SPLIT))
        .noneMatch(steps -> FinishRules.allowSteps(gs, gs.board(), pawn, steps));
  }
}
