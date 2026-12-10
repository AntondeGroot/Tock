package adg.processing;

import static com.adg.openapi.model.TempMessageType.MAKE_MOVE;

import adg.keezen.GameState;
import adg.util.PawnAndCardSelectionValidation;
import adg.util.SelectionValidation;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveRejectionReason;
import com.adg.openapi.model.MoveRequest;
import com.adg.openapi.model.MoveResponse;
import com.adg.openapi.model.MoveResult;
import com.adg.openapi.model.Pawn;
import java.util.Objects;

/**
 * A move as the server takes it, whoever sends it: a player through the moves endpoint, or a
 * computer player. It checks the turn, works out the kind of move from the card and pawns — the
 * sender does not get to name the looser rule — applies the team rule, and then checks the move
 * (CHECK_MOVE) or makes it (MAKE_MOVE).
 */
public final class MoveDispatch {

  private MoveDispatch() {}

  /**
   * The response to {@code moveRequest} sent by {@code playerId}, or null when the request is not
   * a move at all: not their turn to make one, no card or first pawn, or a card and pawns that
   * make no kind of move. The moves endpoint answers those with a 400.
   */
  public static MoveResponse dispatch(GameState gameState, String playerId, MoveRequest moveRequest) {
    if (moveRequest.getTempMessageType() == MAKE_MOVE
        && !Objects.equals(playerId, gameState.getPlayerIdTurn())) {
      return null;
    }
    if (moveRequest.getCardId() == null || moveRequest.getPawn1Id() == null) {
      return null;
    }

    Card card = gameState.getCard(moveRequest.getCardId(), moveRequest.getPlayerId());
    Pawn pawn1 = gameState.getPawn(moveRequest.getPawn1Id());
    Pawn pawn2 = gameState.getPawn(moveRequest.getPawn2Id());
    SelectionValidation validation = PawnAndCardSelectionValidation.validate(pawn1, pawn2, card);
    if (!validation.isValid()) {
      return null;
    }

    MoveResponse response = new MoveResponse();
    // Team-play hand-off: you must finish your own pawns before playing a teammate's. Gated
    // here so every move type (and the preview) inherits it; a no-op when teams are off.
    if (!gameState.isTeamMoveAllowed(playerId, pawn1)) {
      response.setResult(MoveResult.CANNOT_MAKE_MOVE);
      response.setRejectionReason(MoveRejectionReason.MUST_FINISH_OWN_PAWNS_FIRST);
      return response;
    }
    // The server decides what kind of move this is, not the client: the steps are checked by kind.
    moveRequest.setMoveType(validation.getMoveType());
    switch (validation.getMoveType()) {
      case MOVE -> ProcessOnMove.process(gameState, moveRequest, response);
      case SPLIT -> ProcessOnSplit.process(gameState, moveRequest, response);
      case SWITCH -> ProcessOnSwitch.process(gameState, moveRequest, response);
      case ON_BOARD -> ProcessOnBoard.process(gameState, moveRequest, response);
    }
    return response;
  }
}
