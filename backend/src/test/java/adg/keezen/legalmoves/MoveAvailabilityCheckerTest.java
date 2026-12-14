package adg.keezen.legalmoves;

import static org.junit.jupiter.api.Assertions.*;

import adg.keezen.CardsDeckInterface;
import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.keezen.TestCards;
import adg.keezen.TestGames;
import adg.keezen.TestPawns;
import adg.processing.legal.MoveAvailabilityChecker;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.PositionKey;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Unit tests for {@link MoveAvailabilityChecker}.
 *
 * <p>Board layout (8 players): section "N" owns tiles 0-15; finish for player "N"
 * is at tiles 16-19 of section "N", reachable only from section "N-1".
 * Player "0"'s last section (before finish) is section "7".
 *
 * <p>Every test calls {@code hasAvailableMove} with an explicit one-card list so
 * that board/deck state stays predictable regardless of the cards dealt at start.
 */
class MoveAvailabilityCheckerTest {

  private GameState gameState;
  private CardsDeckInterface cardsDeck;

  @BeforeEach
  void setUp() {
    GameSession engine = new GameSession();
    gameState = engine.getGameState();
    cardsDeck = engine.getCardsDeck();
    TestGames.withPlayers(gameState, 8);
  }

  /**
   * Whether player 0 can use this card, which decides whether they may forfeit. Pawns not named
   * stay in the nest. Pawns are "player#pawn", tiles "section/tile"; player 0's finish is 0/16 to
   * 0/19. Pawns in the finish never count: they are exempt from the must-play rule.
   */
  @ParameterizedTest(name = "{0}")
  @CsvSource(delimiter = '|', textBlock = """
    a 5 for a pawn on the board                      |  5 | false | 0#0 0/5                                | true
    a 5 with every pawn in the nest                  |  5 | false |                                        | false
    a 4 for a pawn on the board                      |  4 | false | 0#0 0/5                                | true
    a 4 with every pawn in the nest                  |  4 | false |                                        | false
    a king brings a pawn out                         | 13 | false |                                        | true
    a king with every pawn on the board              | 13 | false | 0#0 0/3; 0#1 0/5; 0#2 0/7; 0#3 0/9     | false
    a king while an own pawn is on the start tile    | 13 | false | 0#0 0/0                                | false
    an ace brings a pawn out                         |  1 | false |                                        | true
    an ace for a pawn on the board                   |  1 | false | 0#0 0/5                                | true
    an ace for a board pawn, the start tile taken    |  1 | false | 0#0 0/0; 0#1 0/5                       | true
    a jack with an opponent to swap with             | 11 | false | 0#0 0/3; 1#0 1/5                       | true
    a jack with no opponent on the board             | 11 | false | 0#0 0/3                                | false
    a jack with no own pawn on the board             | 11 | false | 1#0 1/5                                | false
    a jack whose only opponent is on its start tile  | 11 | false | 0#0 0/3; 1#0 1/0                       | false
    a jack with a second opponent off its start tile | 11 | false | 0#0 0/3; 1#0 1/0; 2#0 2/5              | true
    a 5 with every pawn in the finish                |  5 | false | 0#0 0/16; 0#1 0/17; 0#2 0/18; 0#3 0/19 | false
    a 5 for the one pawn not in the finish           |  5 | false | 0#0 0/16; 0#1 0/17; 0#2 0/18; 0#3 0/3  | true
    a 5 for a finish pawn that could only bounce     |  5 | false | 0#0 0/19                               | false
    a blocked 5 that turns back still counts         |  5 | false | 0#0 0/12; 1#0 1/0                      | true
    a blocked 5 that may not turn back               |  5 | true  | 0#0 0/12; 1#0 1/0                      | false
    a 4 back onto a taken start tile, forward free   |  4 | true  | 0#0 1/4; 1#0 1/0                       | false
    """)
  void aCard_canBePlayed(String situation, int value, boolean exactMoveRequired, String pawns,
      boolean playable) {
    // GIVEN
    gameState.setExactMoveRequired(exactMoveRequired);
    Card card = TestCards.add(cardsDeck, 0, value);
    TestPawns.place(gameState, pawns);

    // WHEN
    boolean available = MoveAvailabilityChecker.hasAvailableMove(gameState, "0", List.of(card));

    // THEN
    assertEquals(playable, available);
  }

  @Test
  void noCards_noMoveAvailable() {
    TestPawns.firstPawnOn(gameState, "0", new PositionKey("0", 5));

    assertFalse(MoveAvailabilityChecker.hasAvailableMove(gameState, "0", List.of()));
  }

  /**
   * Whether player 0 can use a 7, whole or split between two pawns. Player 0's last section before
   * the finish is 7.
   */
  @ParameterizedTest(name = "{0}")
  @CsvSource(delimiter = '|', textBlock = """
    one pawn on the board                        | false | 0#0 0/3                              | true
    every pawn in the nest                       | false |                                      | false
    # Whole: 9 and 10 both cross the blockade on 1/0. Split 1+6 lands on the own pawn; 2+5 fits.
    the first split collides, a later one fits   | true  | 0#0 0/9; 0#1 0/10; 1#0 1/0           | true
    # 13 + 7 runs past 0/19, and there is no second pawn to split with.
    one pawn that would run past the finish      | true  | 0#0 7/13                             | false
    # Whole: both cross the blockade. Split 3+4: 0/15 and 0/13.
    both pawns blocked whole, a split fits       | true  | 0#0 0/12; 0#1 0/9; 1#0 1/0           | true
    # Whole runs past 0/19. Split 2+5: into 0/16, and 5 steps on the board.
    a split into the finish                      | true  | 0#0 7/13; 0#1 0/3                    | true
    # Only into the finish, where pawns cannot pass: 4+3 works if 0#0 goes first, 2+5 if 0#1 does.
    both into the finish, the deeper pawn first  | true  | 0#0 7/15; 0#1 7/14                   | true
    # With 0/19 taken, the only split that fits is 3+4, which puts both pawns on 0/18.
    the only split that fits shares a tile       | true  | 0#0 7/15; 0#1 7/14; 0#2 0/19         | false
    # Whole: both cross the blockade. 1+6 and 3+4 each send player 2 home from 0/15; 2+5 shares 0/14.
    every split that fits sends an opponent home | true  | 0#0 0/12; 0#1 0/9; 1#0 1/0; 2#0 0/15 | true
    """)
  void aSeven_canBePlayed(String situation, boolean exactMoveRequired, String pawns,
      boolean playable) {
    // GIVEN
    gameState.setExactMoveRequired(exactMoveRequired);
    Card card = TestCards.add(cardsDeck, 0, 7);
    TestPawns.place(gameState, pawns);

    // WHEN
    boolean available = MoveAvailabilityChecker.hasAvailableMove(gameState, "0", List.of(card));

    // THEN
    assertEquals(playable, available);
  }
}
