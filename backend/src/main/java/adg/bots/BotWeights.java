package adg.bots;

import java.util.Random;

/**
 * What a computer player values in a position, and how much: the weights of {@link PositionScore}.
 * Kept together in one record so they can be tuned, or trained by playing games, as a whole.
 *
 * @param progress what one step nearer its finish lane is worth, for each of the bot's own pawns
 * @param inFinishLane what a pawn of the bot's inside its finish lane is worth on top: there it is
 *     safe for good, which no tile on the track is
 * @param danger the share of a pawn's progress that counts as lost while an opponent's pawn could
 *     send it home with one card: roughly the chance that one does
 * @param blocking what a pawn on its own start tile is worth for each opponent's pawn it holds up:
 *     no pawn may pass it, so they are stuck behind it
 * @param blockingTeammate what it costs for each of the teammate's pawns it holds up instead
 * @param teammateProgress what one step nearer home is worth for a teammate's pawn: the team wins
 *     together
 * @param opponentProgress what one step nearer home costs for an opponent's pawn: their gain is
 *     the bot's loss, so setting one back — or sending it home — is worth something
 * @param opponentNearlyHome what it costs on top while an opponent's pawn on the track is within
 *     one card of its finish lane: their next turn may well bring it in, out of reach for good
 * @param awkwardFinish what it costs, with exact moves, while a pawn of the bot's near its lane
 *     stands where no single card brings it onto a free finish tile — 4 short of it, say, as the
 *     Four only walks back — so that it may need two cards, or a step back first
 */
public record BotWeights(
    double progress,
    double inFinishLane,
    double danger,
    double blocking,
    double blockingTeammate,
    double teammateProgress,
    double opponentProgress,
    double opponentNearlyHome,
    double awkwardFinish) {

  /** Hand-set starting weights, until training finds better ones. */
  public static final BotWeights DEFAULT =
      new BotWeights(1.0, 10.0, 0.3, 2.0, 1.0, 1.0, 0.5, 8.0, 8.0);

  /** The weights in a row, in the order they are declared. */
  public double[] values() {
    return new double[] {
      progress, inFinishLane, danger, blocking, blockingTeammate,
      teammateProgress, opponentProgress, opponentNearlyHome, awkwardFinish
    };
  }

  /** Weights from a row of values, in the order {@link #values} gives them. */
  public static BotWeights of(double[] v) {
    return new BotWeights(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8]);
  }

  /**
   * These weights, each nudged a little at random — for training, which tries the nudged weights
   * against these to see which play better. Each is multiplied by a factor between {@code 1 -
   * strength} and {@code 1 + strength}, so it moves by at most that share of itself and keeps its
   * sign. The same {@code random}, seeded alike, gives the same nudge.
   */
  public BotWeights mutated(Random random, double strength) {
    double[] v = values();
    for (int i = 0; i < v.length; i++) {
      v[i] *= 1 + strength * (2 * random.nextDouble() - 1);
    }
    return of(v);
  }
}
