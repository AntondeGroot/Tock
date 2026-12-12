package adg.keezen;

import static com.adg.openapi.model.MoveType.MOVE;
import static com.adg.openapi.model.MoveType.ON_BOARD;
import static com.adg.openapi.model.MoveType.SPLIT;
import static com.adg.openapi.model.MoveType.SWITCH;
import static com.adg.openapi.model.TempMessageType.MAKE_MOVE;

import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveRequest;
import com.adg.openapi.model.Pawn;

/** Requests to make a move, as the pawn's owner would send them. */
public final class TestMoves {

  private TestMoves() {}

  /** Move {@code pawn} as many steps as {@code card} is worth. */
  public static MoveRequest move(Pawn pawn, Card card) {
    return request(pawn, card)
        .moveType(MOVE)
        .stepsPawn1(card.getValue());
  }

  /** Bring {@code pawn} out of its nest onto its start tile, with an Ace or a King. */
  public static MoveRequest onBoard(Pawn pawn, Card card) {
    return request(pawn, card).moveType(ON_BOARD);
  }

  /** Split a Seven: {@code pawn1} goes {@code steps1}, {@code pawn2} goes {@code steps2}. */
  public static MoveRequest split(Pawn pawn1, int steps1, Pawn pawn2, Integer steps2, Card card) {
    return request(pawn1, card)
        .moveType(SPLIT)
        .stepsPawn1(steps1)
        .pawn2Id(pawn2.getPawnId())
        .stepsPawn2(steps2);
  }

  /** Swap {@code pawn1} and {@code pawn2} with a Jack. */
  public static MoveRequest switchPawns(Pawn pawn1, Pawn pawn2, Card card) {
    return request(pawn1, card)
        .moveType(SWITCH)
        .pawn2Id(pawn2.getPawnId());
  }

  private static MoveRequest request(Pawn pawn, Card card) {
    return new MoveRequest()
        .playerId(pawn.getPlayerId())
        .pawn1Id(pawn.getPawnId())
        .cardId(card.getUuid())
        .tempMessageType(MAKE_MOVE);
  }
}
