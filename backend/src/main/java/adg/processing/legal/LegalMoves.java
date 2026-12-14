package adg.processing.legal;

import static adg.util.BoardLogic.isPawnOnNest;
import static adg.util.BoardLogic.pawnIsOnNormalBoard;
import static com.adg.openapi.model.MoveResult.CAN_MAKE_MOVE;
import static com.adg.openapi.model.MoveType.MOVE;
import static com.adg.openapi.model.MoveType.ON_BOARD;
import static com.adg.openapi.model.MoveType.SPLIT;
import static com.adg.openapi.model.MoveType.SWITCH;
import static com.adg.openapi.model.TempMessageType.CHECK_MOVE;

import adg.keezen.GameState;
import adg.processing.ProcessOnBoard;
import adg.processing.ProcessOnSplit;
import adg.processing.ProcessOnSwitch;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveRequest;
import com.adg.openapi.model.MoveResponse;
import com.adg.openapi.model.MoveType;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.TempMessageType;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every move a player could make right now with the cards they hold: what a computer player
 * chooses from. Each candidate is checked through the same processing as a real CHECK_MOVE, so the
 * list holds exactly the moves the server would accept.
 *
 * <p>Unlike {@link MoveAvailabilityChecker}, which answers "must play if possible" and so leaves
 * the finish lane out, this includes moves inside the finish lane: a player may well want those.
 *
 * <p>Pawns waiting in the same nest are interchangeable, so a card that brings one out is listed
 * once per nest, not once per pawn in it.
 */
public final class LegalMoves {

  private LegalMoves() {}

  /**
   * One legal move: the card, what kind of move it is, the pawn(s) it moves — {@code pawn2} only
   * for a switch or a split — and the steps each takes (0 for a pawn leaving the nest). {@code
   * checked} is the answer to checking it, which says where it would leave every pawn it moves,
   * so a computer player weighing it need not check it again.
   */
  public record LegalMove(Card card, MoveType type, Pawn pawn1, Pawn pawn2, int stepsPawn1,
                          int stepsPawn2, MoveResponse checked) {

    /** The move as the client sends it: the server works out its kind again from these pieces. */
    public MoveRequest toRequest(String playerId, TempMessageType tempMessageType) {
      MoveRequest req = new MoveRequest();
      req.setPlayerId(playerId);
      req.setCardId(card.getUuid());
      req.setPawn1Id(pawn1.getPawnId());
      if (pawn2 != null) req.setPawn2Id(pawn2.getPawnId());
      req.setStepsPawn1(stepsPawn1);
      req.setStepsPawn2(stepsPawn2);
      req.setTempMessageType(tempMessageType);
      return req;
    }
  }

  /** Every legal move for {@code playerId} with {@code cards}, in the order the cards are given. */
  public static List<LegalMove> of(GameState gs, String playerId, List<Card> cards) {
    Pawns pawns = Pawns.of(gs, playerId);
    List<LegalMove> moves = new ArrayList<>();
    for (Card card : cards) {
      moves.addAll(forCard(gs, playerId, card, pawns));
    }
    return moves;
  }

  /** The pawns a player may move, sorted by where they stand, and every pawn a Jack could reach. */
  private record Pawns(List<Pawn> nestFronts, List<Pawn> onTrack, List<Pawn> inFinish,
                       List<Pawn> othersOnTrack) {

    static Pawns of(GameState gs, String playerId) {
      List<Pawn> controllable = gs.getPawns().stream()
          .filter(p -> gs.mayControlPawn(playerId, p))
          .toList();
      // One pawn per nest: the others in it would make the same move.
      Map<String, Pawn> nestFronts = new LinkedHashMap<>();
      for (Pawn p : controllable) {
        if (isPawnOnNest(p)) nestFronts.putIfAbsent(p.getPlayerId(), p);
      }
      return new Pawns(
          List.copyOf(nestFronts.values()),
          controllable.stream().filter(p -> pawnIsOnNormalBoard(p)).toList(),
          controllable.stream().filter(p -> !isPawnOnNest(p) && !pawnIsOnNormalBoard(p)).toList(),
          gs.getPawns().stream().filter(p -> pawnIsOnNormalBoard(p)).toList());
    }

    /** Pawns a card that only moves forward or back may take: on the track or in the finish. */
    List<Pawn> movable() {
      List<Pawn> all = new ArrayList<>(onTrack);
      all.addAll(inFinish);
      return all;
    }
  }

  private static List<LegalMove> forCard(GameState gs, String playerId, Card card, Pawns pawns) {
    List<LegalMove> moves = new ArrayList<>();
    switch (card.getValue()) {
      case 13 -> addOnBoard(gs, playerId, card, pawns, moves);
      case 1 -> {
        addOnBoard(gs, playerId, card, pawns, moves);
        addSteps(gs, playerId, card, pawns.movable(), 1, moves);
      }
      case 11 -> addSwitches(gs, playerId, card, pawns, moves);
      case 7 -> {
        addSteps(gs, playerId, card, pawns.movable(), 7, moves);
        addSplits(gs, playerId, card, pawns.movable(), moves);
      }
      default -> {
        int steps = card.getValue() == 4 ? -4 : card.getValue();
        addSteps(gs, playerId, card, pawns.movable(), steps, moves);
      }
    }
    return moves;
  }

  private static void addOnBoard(
      GameState gs, String playerId, Card card, Pawns pawns, List<LegalMove> moves) {
    for (Pawn pawn : pawns.nestFronts()) {
      MoveRequest req = request(playerId, card, pawn, null, 0, 0);
      req.setMoveType(ON_BOARD);
      MoveResponse resp = new MoveResponse();
      ProcessOnBoard.process(gs, req, resp);
      if (legal(resp)) moves.add(move(card, ON_BOARD, pawn, null, 0, 0, resp));
    }
  }

  private static void addSteps(GameState gs, String playerId, Card card, List<Pawn> pawns,
                               int steps, List<LegalMove> moves) {
    for (Pawn pawn : pawns) {
      MoveResponse resp =
          MoveChecks.checkMove(gs, playerId, card.getUuid(), pawn.getPawnId(), steps, MOVE);
      if (legal(resp)) moves.add(move(card, MOVE, pawn, null, steps, 0, resp));
    }
  }

  private static void addSwitches(
      GameState gs, String playerId, Card card, Pawns pawns, List<LegalMove> moves) {
    for (Pawn own : pawns.onTrack()) {
      for (Pawn other : pawns.othersOnTrack()) {
        if (own.getPlayerId().equals(other.getPlayerId())) continue;
        MoveRequest req = request(playerId, card, own, other, 0, 0);
        req.setMoveType(SWITCH);
        MoveResponse resp = new MoveResponse();
        ProcessOnSwitch.process(gs, req, resp);
        if (legal(resp)) moves.add(move(card, SWITCH, own, other, 0, 0, resp));
      }
    }
  }

  /** Every split of the 7 over two pawns, in both orders: which moves first can matter. */
  private static void addSplits(
      GameState gs, String playerId, Card card, List<Pawn> pawns, List<LegalMove> moves) {
    for (Pawn first : pawns) {
      for (Pawn second : pawns) {
        if (first == second) continue;
        for (int n = 1; n <= 6; n++) {
          MoveRequest req = request(playerId, card, first, second, n, 7 - n);
          req.setMoveType(SPLIT);
          MoveResponse resp = new MoveResponse();
          ProcessOnSplit.process(gs, req, resp);
          if (legal(resp)) moves.add(move(card, SPLIT, first, second, n, 7 - n, resp));
        }
      }
    }
  }

  private static MoveRequest request(
      String playerId, Card card, Pawn pawn1, Pawn pawn2, int steps1, int steps2) {
    return move(card, null, pawn1, pawn2, steps1, steps2, null).toRequest(playerId, CHECK_MOVE);
  }

  private static LegalMove move(Card card, MoveType type, Pawn pawn1, Pawn pawn2, int steps1,
                                int steps2, MoveResponse checked) {
    return new LegalMove(card, type, pawn1, pawn2, steps1, steps2, checked);
  }

  private static boolean legal(MoveResponse resp) {
    return CAN_MAKE_MOVE.equals(resp.getResult());
  }
}
