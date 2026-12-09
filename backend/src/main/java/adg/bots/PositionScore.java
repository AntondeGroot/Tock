package adg.bots;

import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.PositionKey;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;

/**
 * How good a position is for one computer player: the higher, the better. It weighs where the
 * pawns stand by {@link BotWeights}; the bot plays the move that leaves the best position.
 */
public final class PositionScore {

  private static final int FIRST_FINISH_TILE = 16;
  private static final int START_TILE = 0;
  /**
   * How far ahead of an opponent's pawn one card can send yours home: any card that moves forward
   * — the Seven also split, so 1 to 7 — but not 11 (the Jack swaps) or 13 (the King only brings a
   * pawn out).
   */
  private static final Set<Integer> HIT_FROM_BEHIND = Set.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 12);
  /** How far behind an opponent's pawn the Four, walking back, sends yours home. */
  private static final int HIT_FROM_AHEAD = 4;
  /** The steps one card can take a pawn forward: not 4 (the Four walks back), 11 or 13. */
  private static final Set<Integer> ONE_CARD_FORWARD = Set.of(1, 2, 3, 5, 6, 7, 8, 9, 10, 12);
  private static final int LAST_FINISH_TILE = 19;
  /** The furthest one card takes a pawn forward: the Queen's 12. */
  private static final int ONE_CARD = 12;
  /** How far back a pawn on its start tile holds others up: the most one card could take them. */
  private static final int HOLDS_UP_FROM = 13;

  private final StepsToGo stepsToGo;
  private final Track track;
  private final BotWeights weights;
  private final UnaryOperator<String> teammateOf;
  private final boolean exactMoves;

  /**
   * @param teammateOf a player's teammate, or null without one
   * @param exactMoves whether the game requires exact moves: no going past a free finish tile
   */
  public PositionScore(StepsToGo stepsToGo, Track track, BotWeights weights,
                       UnaryOperator<String> teammateOf, boolean exactMoves) {
    this.stepsToGo = stepsToGo;
    this.track = track;
    this.weights = weights;
    this.teammateOf = teammateOf;
    this.exactMoves = exactMoves;
  }

  /** The score of {@code positions} for the player {@code botId}. */
  public double of(Positions positions, String botId) {
    String teammate = teammateOf.apply(botId);
    List<Map.Entry<PawnId, PositionKey>> othersOnTrack = positions.tiles().entrySet().stream()
        .filter(p -> !p.getKey().getPlayerId().equals(botId) && onTrack(p.getValue()))
        .toList();
    List<PositionKey> opponentsOnTrack = othersOnTrack.stream()
        .filter(p -> !p.getKey().getPlayerId().equals(teammate))
        .map(Map.Entry::getValue)
        .toList();
    double score = 0;
    for (Map.Entry<PawnId, PositionKey> pawn : positions.tiles().entrySet()) {
      String owner = pawn.getKey().getPlayerId();
      int toGo = stepsToGo.of(owner, pawn.getValue());
      if (owner.equals(botId)) {
        score += ownPawn(owner, pawn.getValue(), opponentsOnTrack);
        if (exactMoves && awkwardToFinish(owner, pawn.getValue(), positions)) {
          score -= weights.awkwardFinish();
        }
        score += blocking(owner, pawn.getValue(), othersOnTrack, teammate);
      } else if (owner.equals(teammate)) {
        score -= weights.teammateProgress() * toGo;
      } else {
        score += weights.opponentProgress() * toGo;
        if (onTrack(pawn.getValue()) && toGo <= ONE_CARD) score -= weights.opponentNearlyHome();
      }
    }
    return score;
  }

  /** What one of the bot's pawns adds: its progress, a bonus in the finish lane, less its danger. */
  private double ownPawn(String owner, PositionKey tile, List<PositionKey> opponentsOnTrack) {
    int toGo = stepsToGo.of(owner, tile);
    double value = -weights.progress() * toGo;
    if (tile.getTileNr() >= FIRST_FINISH_TILE) value += weights.inFinishLane();
    if (inReachOfAny(owner, tile, opponentsOnTrack)) {
      int madeSoFar = stepsToGo.of(owner, new PositionKey(owner, -1)) - toGo;
      value -= weights.danger() * weights.progress() * madeSoFar;
    }
    return value;
  }

  /**
   * Whether a pawn near its finish lane stands where no single card brings it onto a free finish
   * tile. With exact moves it may not go past one, nor past its own pawns in the lane, so it can
   * only land on the free tiles before the first of those; and no card moves forward 4, 11 or 13.
   */
  private boolean awkwardToFinish(String owner, PositionKey tile, Positions positions) {
    if (!onTrack(tile)) return false;
    int toLane = stepsToGo.of(owner, tile);
    boolean anyFree = false;
    for (int finishTile = FIRST_FINISH_TILE; finishTile <= LAST_FINISH_TILE; finishTile++) {
      if (positions.tiles().containsValue(new PositionKey(owner, finishTile))) break;
      anyFree = true;
      int steps = toLane + finishTile - FIRST_FINISH_TILE;
      if (steps > ONE_CARD || ONE_CARD_FORWARD.contains(steps)) return false;
    }
    return anyFree;
  }

  /**
   * What a pawn on its own start tile is worth for blocking: no pawn may pass it, so it holds up
   * every other pawn whose way home runs past it within one card's reach. Good against opponents;
   * in the teammate's way, it costs instead.
   */
  private double blocking(String owner, PositionKey tile,
                          List<Map.Entry<PawnId, PositionKey>> othersOnTrack, String teammate) {
    if (!tile.getPlayerId().equals(owner) || tile.getTileNr() != START_TILE) return 0;
    double value = 0;
    for (Map.Entry<PawnId, PositionKey> other : othersOnTrack) {
      String otherOwner = other.getKey().getPlayerId();
      int behind = track.stepsForward(other.getValue(), tile);
      boolean heldUp = behind >= 1 && behind <= HOLDS_UP_FROM
          && behind < stepsToGo.of(otherOwner, other.getValue());
      if (heldUp) {
        value += otherOwner.equals(teammate) ? -weights.blockingTeammate() : weights.blocking();
      }
    }
    return value;
  }

  /**
   * Whether an opponent's pawn could send this one home with a single card. Never on the bot's own
   * start tile, where no pawn may land on it, nor off the track.
   */
  private boolean inReachOfAny(String owner, PositionKey tile, List<PositionKey> opponents) {
    if (!onTrack(tile) || (tile.getPlayerId().equals(owner) && tile.getTileNr() == START_TILE)) {
      return false;
    }
    return opponents.stream().anyMatch(o ->
        HIT_FROM_BEHIND.contains(track.stepsForward(o, tile))
            || track.stepsForward(tile, o) == HIT_FROM_AHEAD);
  }

  private static boolean onTrack(PositionKey tile) {
    return tile.getTileNr() >= 0 && tile.getTileNr() < FIRST_FINISH_TILE;
  }
}
