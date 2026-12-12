package adg.processing;

import static org.junit.jupiter.api.Assertions.assertNull;

import com.adg.openapi.model.MoveResponse;
import com.adg.openapi.model.MoveType;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.PositionKey;
import java.util.List;
import org.junit.jupiter.api.Test;

class MoveResponsesTest {

  @Test
  void clearResponseNullsEveryField() {
    MoveResponse r = new MoveResponse();
    r.setPawn1(new Pawn("0", new PawnId("0", 0), new PositionKey("0", 1), new PositionKey("0", -1)));
    r.setPawn2(new Pawn("0", new PawnId("0", 1), new PositionKey("0", 2), new PositionKey("0", -2)));
    r.setMoveType(MoveType.MOVE);
    r.setMovePawn1(List.of(new PositionKey("0", 1)));
    r.setMovePawn2(List.of(new PositionKey("0", 2)));

    MoveResponses.clear(r);

    assertNull(r.getPawn1());
    assertNull(r.getPawn2());
    assertNull(r.getMoveType());
    assertNull(r.getMovePawn1());
    assertNull(r.getMovePawn2());
  }
}
