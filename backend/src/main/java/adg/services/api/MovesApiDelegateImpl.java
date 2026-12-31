package adg.services.api;

import static com.adg.openapi.model.TempMessageType.CHECK_MOVE;
import static com.adg.openapi.model.TempMessageType.MAKE_MOVE;

import adg.keezen.GameRegistry;
import adg.keezen.GameSession;
import adg.processing.MoveDispatch;
import adg.processing.legal.CapturingSplit;
import adg.processing.legal.SevenSplitRecommender;
import adg.services.bots.BotTurnDriver;
import adg.services.sse.SseEmitterService;
import com.adg.openapi.api.MovesApiDelegate;
import com.adg.openapi.model.MoveRejectionReason;
import com.adg.openapi.model.MoveRequest;
import com.adg.openapi.model.MoveResponse;
import com.adg.openapi.model.TestMoveResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
public class MovesApiDelegateImpl implements MovesApiDelegate {

  private static final Logger log = LoggerFactory.getLogger(MovesApiDelegateImpl.class);

  @Autowired
  private SseEmitterService sseEmitterService;

  @Autowired
  private BotTurnDriver botTurnDriver;

  @Override
  public ResponseEntity<TestMoveResponse> checkMove(
      String sessionId, String playerId, MoveRequest moveRequest) {
    moveRequest.setTempMessageType(CHECK_MOVE);
    ResponseEntity<MoveResponse> result = dispatchMove(sessionId, playerId, moveRequest);
    if (!result.getStatusCode().is2xxSuccessful()) {
      return ResponseEntity.status(result.getStatusCode()).build();
    }
    MoveResponse move = result.getBody();
    if (move == null) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
    TestMoveResponse testMoveResponse = new TestMoveResponse();
    if (move.getMovePawn1() != null && !move.getMovePawn1().isEmpty()) {
      testMoveResponse.addTilesItem(move.getMovePawn1().getLast());
    }
    if (move.getMovePawn2() != null && !move.getMovePawn2().isEmpty()) {
      testMoveResponse.addTilesItem(move.getMovePawn2().getLast());
    }
    if (move.getBlockedTile() != null) {
      testMoveResponse.addBlockedTilesItem(move.getBlockedTile());
    }

    // For a 7-split, suggest the allocation that captures the pawn the player pointed at, or else
    // the one that lands a pawn deepest in the finish (the obvious intent). Pawn order is preserved
    // and only valid splits are suggested; null when N/A.
    GameSession session = GameRegistry.getGame(sessionId);
    if (session != null) {
      int[] recommended = moveRequest.getTargetPawnId() != null
          ? CapturingSplit.find(session.getGameState(), moveRequest)
          : SevenSplitRecommender.recommend(session.getGameState(), moveRequest);
      if (recommended != null) {
        testMoveResponse.setRecommendedStepsPawn1(recommended[0]);
        testMoveResponse.setRecommendedStepsPawn2(recommended[1]);
      }
    }
    return ResponseEntity.ok(testMoveResponse);
  }

  @Override
  public ResponseEntity<MoveResponse> makeMove(
      String sessionId, String playerId, MoveRequest moveRequest) {
    moveRequest.setTempMessageType(MAKE_MOVE);
    return dispatchMove(sessionId, playerId, moveRequest);
  }

  @Override
  public ResponseEntity<MoveResponse> getLastMove(String sessionId) {
    GameSession session = Games.require(sessionId);
    MoveResponse last = session.getLastMoveResponse();
    if (last == null) {
      return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
    return ResponseEntity.ok(last);
  }

  private ResponseEntity<MoveResponse> dispatchMove(
      String sessionId, String playerId, MoveRequest moveRequest) {
    GameSession gameSession = Games.require(sessionId);
    MoveResponse response =
        MoveDispatch.dispatch(gameSession.getGameState(), playerId, moveRequest);
    if (response == null) {
      return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
    }

    // A move the team rule turned away never reached the board: nothing to remember or push. Only
    // that rule gives this reason (MoveDispatch); a move refused on the board itself is pushed.
    if (moveRequest.getTempMessageType() == MAKE_MOVE
        && response.getRejectionReason() != MoveRejectionReason.MUST_FINISH_OWN_PAWNS_FIRST) {
      gameSession.setLastMoveResponse(response);
      log.info("Move made: sessionId={} playerId={} card={} type={}",
          sessionId, playerId, moveRequest.getCardId(), moveRequest.getMoveType());
      sseEmitterService.push(sessionId, gameSession);
      botTurnDriver.ensureDriving(sessionId); // a bot may be next
    }

    return new ResponseEntity<>(response, HttpStatus.OK);
  }
}