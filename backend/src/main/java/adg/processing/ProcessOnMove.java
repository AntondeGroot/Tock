package adg.processing;

import static adg.util.BoardLogic.isPawnOnFinish;
import static com.adg.openapi.model.MoveResult.CANNOT_MAKE_MOVE;
import static com.adg.openapi.model.MoveType.MOVE;

import adg.keezen.Board;
import adg.keezen.GameState;
import adg.util.Log;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveRejectionReason;
import com.adg.openapi.model.MoveRequest;
import com.adg.openapi.model.MoveResponse;
import com.adg.openapi.model.MoveResult;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.PositionKey;
import java.util.Optional;

public class ProcessOnMove {

  // ── Board geometry ────────────────────────────────────────────────────────

  private static final int START_TILE = 0; // first board tile of a section
  private static final int LAST_TILE = 15; // last board tile of a section (before the finish)
  private static final int SECTION_SIZE = 16; // a section spans tiles 0..15
  private static final int FIRST_CORNER = 1; // the corners a trail marks: 1, 7 and 13
  private static final int LAST_CORNER = 13;

  // ── Entry points ──────────────────────────────────────────────────────────

  public static void process(GameState gs, MoveRequest moveMessage, MoveResponse response) {
    new ProcessOnMove(gs, gs.board(), moveMessage, response, true).execute();
  }

  /**
   * Move one pawn of a 7-split: the pawn moves, but no card is played and the turn goes on — the
   * split plays its Seven once, when both pawns have moved.
   */
  static void halfOfASplit(GameState gs, MoveRequest moveMessage, MoveResponse response) {
    new ProcessOnMove(gs, gs.board(), moveMessage, response, false).execute();
  }

  /**
   * Check a move against {@code board} rather than the real one: the second pawn of a 7-split is
   * checked on the board as it will be once the first pawn has moved. Only for a CHECK_MOVE — a
   * move is carried out on the real board.
   */
  public static void check(
      GameState gs, Board board, MoveRequest moveMessage, MoveResponse response) {
    new ProcessOnMove(gs, board, moveMessage, response, true).execute();
  }

  // ── Instance state ────────────────────────────────────────────────────────

  private final GameState gs;
  /** Where the pawns stand, as this move sees it: the real board, or a 7-split's what-if board. */
  private final Board board;
  private final MoveRequest moveMessage;
  private final MoveResponse response;
  /** Whether making the move plays its card and ends the turn: not for half of a 7-split. */
  private final boolean playsTheCard;

  private Pawn pawn1;
  private Card card;
  private String pawnOwnerId;
  private PositionKey currentTileId;
  /** The section the route is in so far: the player whose stretch of the board it is. */
  private String sectionId;
  private int nrSteps;
  /** The tile the pawn lands on in {@link #sectionId}, as the route works it out. */
  private int targetTileNr;
  private final WaypointTrail trail = new WaypointTrail();

  private ProcessOnMove(
      GameState gs,
      Board board,
      MoveRequest moveMessage,
      MoveResponse response,
      boolean playsTheCard) {
    this.gs = gs;
    this.board = board;
    this.moveMessage = moveMessage;
    this.response = response;
    this.playsTheCard = playsTheCard;
  }

  // ── Rejection helpers ─────────────────────────────────────────────────────

  private void reject(MoveResult result, MoveRejectionReason reason) {
    MoveResponses.reject(response, result, reason);
  }

  private void reject(MoveResult result, MoveRejectionReason reason, int detail) {
    MoveResponses.reject(response, result, reason, detail);
  }

  /** Refuse the move: the start tile {@code startTile}, blockaded, is in its way. */
  private void rejectBlockedBy(PositionKey startTile) {
    reject(CANNOT_MAKE_MOVE, MoveRejectionReason.CANNOT_PASS_START_TILE);
    markBlocker(startTile);
  }

  // ── Execution ─────────────────────────────────────────────────────────────

  private void execute() {
    pawn1 = board.getPawn(moveMessage.getPawn1Id());
    card = gs.getCard(moveMessage.getCardId(), moveMessage.getPlayerId());

    Optional<MovePreconditions.Refusal> refusal =
        MovePreconditions.check(gs, moveMessage, pawn1, card);
    if (refusal.isPresent()) {
      reject(refusal.get().result(), refusal.get().reason());
      return;
    }

    initializeRouting();
    trail.add(currentTileId);
    response.setMoveType(MOVE);
    Log.info("ProcessOnMove: received msg: " + moveMessage);

    if (isForwardCrossSection())    { routeForwardCrossSection(); return; }
    if (isNormalRouteInSection())   { routeNormalInSection();     return; }
    if (targetTileNr < START_TILE)  { routeBackward();            return; }
    if (targetTileNr == START_TILE) { routeBackwardToStartTile(); return; }
    if (isPawnOnFinish(pawn1))      { routeAlreadyOnFinish();     return; }
    if (isEnteringFinish())         { routeEnteringFinish(); }
  }

  // ── Routing setup ─────────────────────────────────────────────────────────

  private void initializeRouting() {
    currentTileId = pawn1.getCurrentTileId();
    // A pawn always travels towards ITS OWN finish, so the route is read in the owner's frame of
    // reference — which is not the mover's in team play, where you play a teammate's pawns.
    pawnOwnerId = pawn1.getPlayerId();
    sectionId = currentTileId.getPlayerId();
    nrSteps = moveMessage.getStepsPawn1();
    targetTileNr = currentTileId.getTileNr() + nrSteps;
  }

  private boolean isForwardCrossSection() {
    return targetTileNr > LAST_TILE
        && !gs.isPawnOnLastSection(pawnOwnerId, sectionId)
        && !isPawnOnFinish(pawn1);
  }

  private boolean isNormalRouteInSection() {
    return targetTileNr > START_TILE && targetTileNr <= LAST_TILE && !isPawnOnFinish(pawn1);
  }

  private boolean isEnteringFinish() {
    return targetTileNr > LAST_TILE && gs.isPawnOnLastSection(pawnOwnerId, sectionId);
  }

  // ── Route: forward cross-section ─────────────────────────────────────────

  private void routeForwardCrossSection() {
    Log.info("ProcessOnMove: normal route between 0,15 but could move to next section");
    addLandmarksToSectionEnd();
    PositionKey nextSectionStart = new PositionKey(gs.nextPlayerId(sectionId), START_TILE);
    if (board.canPassStartTile(pawn1, nextSectionStart)) {
      enterNextSection();
    } else if (!reverseBackInCurrentSection()) {
      return;
    }
    finalizeMoveToPosition(new PositionKey(sectionId, targetTileNr));
  }

  private void addLandmarksToSectionEnd() {
    int from = currentTileId.getTileNr();
    trail.addCornersBetween(sectionId, from, LAST_TILE);
    if (from < LAST_TILE) trail.add(sectionId, LAST_TILE);
  }

  private void enterNextSection() {
    Log.info("ProcessOnMove: normal route can move to the next section");
    targetTileNr = targetTileNr % SECTION_SIZE;
    sectionId = gs.nextPlayerId(sectionId);
    trail.addCornersBetween(sectionId, START_TILE, targetTileNr);
  }

  private boolean reverseBackInCurrentSection() {
    Log.info("ProcessOnMove: normal route is blocked by a start tile, move backwards");
    if (gs.isExactMoveRequired()) {
      rejectBlockedBy(new PositionKey(gs.nextPlayerId(sectionId), START_TILE));
      return false;
    }
    targetTileNr = LAST_TILE - targetTileNr % LAST_TILE;
    trail.add(sectionId, LAST_TILE);
    trail.addCornersBetween(sectionId, LAST_TILE, targetTileNr);
    return true;
  }

  // ── Route: normal within section ─────────────────────────────────────────

  private void routeNormalInSection() {
    Log.info("ProcessOnMove: normal route between 0,15");
    addWaypointsWithinSection();
    finalizeMoveToPosition(new PositionKey(sectionId, targetTileNr));
  }

  private void addWaypointsWithinSection() {
    trail.addCornersBetween(sectionId, currentTileId.getTileNr(), targetTileNr);
  }

  // ── Route: backward past section ─────────────────────────────────────────

  private void routeBackward() {
    Log.info("ProcessOnMove: pawn goes backwards");
    if (currentTileId.getTileNr() > FIRST_CORNER) trail.add(sectionId, FIRST_CORNER);
    PositionKey ownStartTile = new PositionKey(sectionId, START_TILE);
    if (board.canPassStartTile(pawn1, ownStartTile)) {
      crossIntoPreviousSection();
    } else if (!reverseForwardFromStartTile()) {
      return;
    }
    finalizeMoveToPosition(new PositionKey(sectionId, targetTileNr));
  }

  private void crossIntoPreviousSection() {
    targetTileNr = SECTION_SIZE + targetTileNr;
    sectionId = gs.previousPlayerId(sectionId);
    if (targetTileNr < LAST_CORNER) trail.add(sectionId, LAST_CORNER);
  }

  private boolean reverseForwardFromStartTile() {
    Log.info("ProcessOnMove: pawn wants to go backwards but is blocked by a start tile, goes forwards");
    if (gs.isExactMoveRequired()) {
      rejectBlockedBy(new PositionKey(sectionId, START_TILE));
      return false;
    }
    targetTileNr = -targetTileNr + 2;
    return true;
  }

  // ── Route: backward landing exactly on start tile ────────────────────────

  private void routeBackwardToStartTile() {
    Log.info("ProcessOnMove: pawn ends exactly on start tile");
    if (currentTileId.getTileNr() > FIRST_CORNER) trail.add(sectionId, FIRST_CORNER);
    PositionKey startTile = new PositionKey(sectionId, START_TILE);
    if (board.canMoveToTile(pawn1, startTile)) {
      landOnTile(startTile);
    } else if (startTileIsBlockedByOwnPawn(startTile)) {
      MoveResponses.rejectOwnPawnOn(response, startTile);
    } else {
      landBeyondBlockadedStartTile();
    }
  }

  private boolean startTileIsBlockedByOwnPawn(PositionKey startTile) {
    return !board.tileIsABlockade(startTile)
        && board.cannotMoveToTileBecauseSamePlayer(pawn1, startTile);
  }

  /** Three steps back, then the blockade turns the pawn around for its last step. */
  private void landBeyondBlockadedStartTile() {
    PositionKey tile2 = new PositionKey(sectionId, 2);
    if (!gs.isExactMoveRequired() && board.canMoveToTile(pawn1, tile2)) {
      landOnTile(tile2);
      return;
    }
    rejectBlockedBy(new PositionKey(sectionId, START_TILE));
  }

  // ── Route: pawn already on finish ────────────────────────────────────────

  private void routeAlreadyOnFinish() {
    Log.info("ProcessOnMove: pawn is already on the finish");
    if (board.isPawnTightlyClosedIn(pawn1, currentTileId)) {
      reject(CANNOT_MAKE_MOVE, MoveRejectionReason.PAWN_CLOSED_IN_FINISH);
      markBlocker(finishTile(currentTileId.getTileNr() + Integer.signum(nrSteps)));
      return;
    }
    if (movesOutOfFinish()) {
      reject(CANNOT_MAKE_MOVE, MoveRejectionReason.CANNOT_MOVE_OUT_OF_FINISH);
      return;
    }
    if (gs.isExactMoveRequired()) {
      moveOnFinishExactly();
      return;
    }
    if (board.isPawnLooselyClosedIn(pawn1, currentTileId)) {
      executePingPongMove();
      return;
    }
    executeFinishMoveWithOvershootCheck();
  }

  /**
   * Whether this move would take the pawn back out of the finish, with the option that forbids it
   * enabled. Only the four moves backwards, so it is the only card that can do this — but the test
   * is on where the pawn LANDS, not on the card: a four that bounces off a wall inside the lane
   * never leaves it, and must stay legal.
   */
  private boolean movesOutOfFinish() {
    return gs.isCannotMoveOutOfFinish()
        && nrSteps < 0
        && board.moveAndCheckEveryTile(pawn1, currentTileId, nrSteps).getTileNr() <= LAST_TILE;
  }

  /**
   * With exactMoveRequired only a straight path counts, so the single question is whether the pawn
   * has to bounce off a wall — not where it ends up. A bouncing pawn can land on the tile it could
   * have reached anyway, or even back on its own tile, so comparing landing tiles lets such moves
   * through.
   */
  private void moveOnFinishExactly() {
    if (board.moveBouncesOffWall(pawn1, currentTileId, nrSteps)) {
      rejectBounceAsNotExact();
      return;
    }
    landOnFinishTile(board.moveAndCheckEveryTile(pawn1, currentTileId, nrSteps));
  }

  private void rejectBounceAsNotExact() {
    if (nrSteps < 0) {
      // Bouncing backwards means own pawns box this one in from behind.
      reject(CANNOT_MAKE_MOVE, MoveRejectionReason.PAWN_CLOSED_IN_FINISH);
      markBlocker(nearestPawnBehindInFinish());
      return;
    }
    int highestReachable = board.checkHighestTileNrYouCanMoveTo(pawn1, currentTileId, nrSteps);
    reject(CANNOT_MAKE_MOVE, MoveRejectionReason.MUST_MOVE_EXACT_STEPS,
        highestReachable - currentTileId.getTileNr());
    markBlocker(finishTile(highestReachable + 1));
  }

  /** The tile {@code tileNr} of the finish lane the pawn is in. */
  private PositionKey finishTile(int tileNr) {
    return new PositionKey(sectionId, tileNr);
  }

  /** The first pawn behind this one in its finish lane, or null when there is none. */
  private PositionKey nearestPawnBehindInFinish() {
    for (int tileNr = currentTileId.getTileNr() - 1; tileNr > LAST_TILE; tileNr--) {
      if (board.getPawn(finishTile(tileNr)) != null) return finishTile(tileNr);
    }
    return null;
  }

  private void executePingPongMove() {
    trail.replaceWith(board.pingpongMove(pawn1, currentTileId, nrSteps));
    executeMoveAlongTrail(trail.last());
  }

  private void executeFinishMoveWithOvershootCheck() {
    PositionKey targetTileId = board.moveAndCheckEveryTile(pawn1, currentTileId, nrSteps);
    if (nrSteps > 0) {
      int highestReachable = board.checkHighestTileNrYouCanMoveTo(pawn1, currentTileId, nrSteps);
      if (highestReachable > targetTileId.getTileNr()) {
        addFinishBounceWaypoint(highestReachable);
      }
    }
    landOnFinishTile(targetTileId);
  }

  private void landOnFinishTile(PositionKey targetTileId) {
    addFinishReverseWaypoints(targetTileId);
    landOnTile(targetTileId);
  }

  private void addFinishBounceWaypoint(int highestReachable) {
    Log.info("ProcessOnMove: pawn moves out of the finish");
    trail.add(sectionId, highestReachable);
  }

  private void addFinishReverseWaypoints(PositionKey targetTile) {
    if (targetTile.getTileNr() < LAST_TILE) {
      trail.add(targetTile.getPlayerId(), LAST_TILE);
    }
    trail.addCornersBetween(targetTile.getPlayerId(), LAST_TILE, targetTile.getTileNr());
  }

  // ── Route: entering finish from last section ──────────────────────────────

  private void routeEnteringFinish() {
    Log.info("ProcessOnMove: pawn is on last section and goes into finish");
    addLandmarksToSectionEnd();
    PositionKey targetTileId = board.moveAndCheckEveryTile(pawn1, currentTileId, nrSteps);
    if (board.moveBouncesOffWall(pawn1, currentTileId, nrSteps)) {
      if (!addEnteringFinishOvershootWaypoints(targetTileId, highestReachableFinishTile())) return;
    }
    if (board.cannotMoveToTileBecauseSamePlayer(pawn1, targetTileId)) {
      MoveResponses.clear(response);
      MoveResponses.rejectOwnPawnOn(response, targetTileId);
      return;
    }
    landOnTile(targetTileId);
  }

  /**
   * The furthest tile in the finish lane this move can reach. The look-ahead starts at finish tile
   * 15 (the entry point) with only the steps that reach into the lane: starting from
   * {@code currentTileId} would make checkHighestTileNrYouCanMoveTo check main-board tiles of the
   * player's own section, which can incorrectly truncate the look-ahead if own pawns sit there.
   */
  private int highestReachableFinishTile() {
    int stepsIntoFinish = targetTileNr - LAST_TILE;
    return board.checkHighestTileNrYouCanMoveTo(
        pawn1, new PositionKey(gs.nextPlayerId(sectionId), LAST_TILE), stepsIntoFinish);
  }

  private boolean addEnteringFinishOvershootWaypoints(
      PositionKey targetTileId, int highestReachable) {
    if (gs.isExactMoveRequired()) {
      reject(CANNOT_MAKE_MOVE, MoveRejectionReason.MUST_MOVE_EXACT_STEPS,
          highestReachable - currentTileId.getTileNr());
      markBlocker(new PositionKey(gs.nextPlayerId(sectionId), highestReachable + 1));
      return false;
    }
    if (highestReachable > LAST_TILE) {
      trail.add(gs.nextPlayerId(sectionId), highestReachable);
      if (targetTileId.getTileNr() < LAST_TILE) {
        trail.add(targetTileId.getPlayerId(), LAST_TILE);
      }
    }
    trail.addCornersBetween(targetTileId.getPlayerId(), LAST_TILE, targetTileId.getTileNr());
    return true;
  }

  // ── Common helpers ────────────────────────────────────────────────────────

  private void finalizeMoveToPosition(PositionKey nextTileId) {
    trail.add(nextTileId);
    if (board.canMoveToTile(pawn1, nextTileId)) {
      executeMoveAlongTrail(nextTileId);
    } else if (board.cannotMoveToTileBecauseSamePlayer(pawn1, nextTileId)) {
      MoveResponses.rejectOwnPawnOn(response, nextTileId);
    } else {
      reject(CANNOT_MAKE_MOVE, MoveRejectionReason.DESTINATION_BLOCKED);
      markBlocker(nextTileId);
    }
  }

  /**
   * Name {@code tile} as what stops this move, so the preview can mark where the problem is — but
   * only when a pawn stands there: the end of the finish lane is a wall with nothing to point at.
   */
  private void markBlocker(PositionKey tile) {
    if (tile != null && board.getPawn(tile) != null) {
      response.setBlockedTile(tile);
    }
  }

  /** Land on {@code targetTile}: it closes the trail, and the move is carried out along it. */
  private void landOnTile(PositionKey targetTile) {
    trail.add(targetTile);
    executeMoveAlongTrail(targetTile);
  }

  /** Publish the trail as this move's path and carry the move out, landing on {@code targetTile}. */
  private void executeMoveAlongTrail(PositionKey targetTile) {
    response.setMovePawn1(trail.toList());
    MoveExecutor.execute(gs, board, pawn1, targetTile, moveMessage, response, playsTheCard);
  }
}