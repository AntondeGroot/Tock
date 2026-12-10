package adg.bots;

import static adg.keezen.UnitTests.GameStateUtil.createGame_With_NPlayers;
import static org.junit.jupiter.api.Assertions.assertTrue;

import adg.keezen.GameSession;
import adg.keezen.GameState;
import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.PositionKey;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@link PositionScore}: how good a position is for a computer player, which plays the move that
 * leaves the best one. Four seats; the bot is player 0, and every pawn starts in its nest.
 */
class PositionScoreTest {

  private GameSession engine;
  private GameState gameState;
  private PositionScore score;

  @BeforeEach
  void setUp() {
    engine = new GameSession();
    gameState = engine.getGameState();
    createGame_With_NPlayers(gameState, 4);
    score = scoreFor(gameState);
  }

  @AfterEach
  void tearDown() {
    gameState.tearDown();
    engine.getCardsDeck().reset();
  }

  // Getting pawns home is the game, so a pawn further along is better than the same pawn further
  // back: here one of player 0's pawns stands on tile 9 rather than tile 3 of its own section.
  @Test
  void aPawnFurtherAlong_scoresHigher() {
    PawnId pawn = new PawnId("0", 0);
    Positions behind = Positions.of(gameState).with(pawn, new PositionKey("0", 3));
    Positions ahead = behind.with(pawn, new PositionKey("0", 9));

    assertTrue(score.of(ahead, "0") > score.of(behind, "0"));
  }

  // A pawn inside its finish lane is safe for good: nothing can send it home any more. So the one
  // step that takes a pawn into the lane, from the last tile before it, is worth more than six
  // steps along the track with another pawn — which is the most a plain card could add there.
  @Test
  void steppingIntoTheFinishLane_isWorthMoreThanAPlainMoveOnTheTrack() {
    PawnId nearlyHome = new PawnId("0", 0);
    PawnId other = new PawnId("0", 1);
    Positions before = Positions.of(gameState)
        .with(nearlyHome, new PositionKey("3", 15))
        .with(other, new PositionKey("0", 3));

    double intoTheLane = score.of(before.with(nearlyHome, new PositionKey("0", 16)), "0");
    double sixAlong = score.of(before.with(other, new PositionKey("0", 9)), "0");

    assertTrue(intoTheLane > sixAlong);
  }

  // A pawn an opponent's pawn could send home with one card is at risk of losing everything it has
  // walked so far: a card ending 5 steps on from the opponent, or a Four walking back onto it from
  // 4 steps ahead. Out of reach, or on its own start tile, where no pawn may land, it is safe.
  // Measured as how much the score drops when player 1's pawn comes out of its nest onto the same
  // tile, so how good that is for player 1 drops out of the comparison.
  @Test
  void aPawnInAnOpponentsReach_scoresLower_butNotOnItsOwnStartTile() {
    PositionKey behind = new PositionKey("1", 3);
    double fiveAhead = drop(new PositionKey("1", 8), behind);
    double elevenAhead = drop(new PositionKey("1", 14), behind);
    assertTrue(fiveAhead > elevenAhead);

    PositionKey ahead = new PositionKey("1", 12);
    double fourBehind = drop(new PositionKey("1", 8), ahead);
    double sixBehind = drop(new PositionKey("1", 6), ahead);
    assertTrue(fourBehind > sixBehind);

    PositionKey behindTheStart = new PositionKey("3", 11);
    double onOwnStart = drop(new PositionKey("0", 0), behindTheStart);
    double farAway = drop(new PositionKey("2", 5), behindTheStart);
    assertTrue(onOwnStart <= farAway); // no danger there (it even blocks: see the next test)
  }

  // No pawn may pass a pawn on its own start tile, so resting there holds up whoever comes behind
  // it. Against an opponent that is worth something: player 0 loses less when player 1 comes out
  // 5 steps behind its start tile, and stuck there, than with its pawn far away. In a team game
  // the pawn behind may be the teammate's (player 2 sits opposite player 0), and then it is only
  // in the way: player 0 loses more with its pawn resting there than far away.
  @Test
  void aPawnOnItsOwnStartTile_holdsUpOpponents_butIsInTheTeammatesWay() {
    PositionKey behindTheStart = new PositionKey("3", 11);
    PositionKey onOwnStart = new PositionKey("0", 0);
    PositionKey farAway = new PositionKey("2", 5);

    assertTrue(drop(onOwnStart, behindTheStart) < drop(farAway, behindTheStart));

    GameSession teamEngine = new GameSession();
    GameState teamGame = teamEngine.getGameState();
    teamGame.setTeamPlay(true);
    createGame_With_NPlayers(teamGame, 4);
    PositionScore teamScore = scoreFor(teamGame);
    PawnId teammates = new PawnId("2", 0);
    assertTrue(drop(teamScore, teamGame, onOwnStart, teammates, behindTheStart)
        > drop(teamScore, teamGame, farAway, teammates, behindTheStart));
    teamGame.tearDown();
    teamEngine.getCardsDeck().reset();
  }

  // Everyone else's progress counts too: an opponent's gain is the bot's loss, and in a team game
  // the teammate's gain is the team's. So sending player 1's pawn home from 8 steps out raises
  // player 0's score — and in a team game, sending player 2's (its teammate's) home lowers it.
  @Test
  void sendingAnOpponentHome_raisesTheScore_andSendingTheTeammateHome_lowersIt() {
    PawnId opponents = new PawnId("1", 0);
    Positions opponentOut = Positions.of(gameState).with(opponents, new PositionKey("1", 8));
    Positions opponentHome = opponentOut.with(opponents, new PositionKey("1", -1));
    assertTrue(score.of(opponentHome, "0") > score.of(opponentOut, "0"));

    GameSession teamEngine = new GameSession();
    GameState teamGame = teamEngine.getGameState();
    teamGame.setTeamPlay(true);
    createGame_With_NPlayers(teamGame, 4);
    PositionScore teamScore = scoreFor(teamGame);
    PawnId teammates = new PawnId("2", 0);
    Positions teammateOut = Positions.of(teamGame).with(teammates, new PositionKey("2", 8));
    Positions teammateHome = teammateOut.with(teammates, new PositionKey("2", -1));
    assertTrue(teamScore.of(teammateHome, "0") < teamScore.of(teammateOut, "0"));
    teamGame.tearDown();
    teamEngine.getCardsDeck().reset();
  }

  // An opponent's pawn within one card of its finish lane may be in next turn, and out of reach
  // for good. So setting it back 10 steps from there is worth more than setting back one that has
  // a long way to go anyway — which is what makes a Jack swap with it, or sending it home, count.
  // Player 1's lane is entered from player 0's tile 15: on player 0's tile 6 a pawn of player 1
  // has 10 to go, on player 3's tile 12 it has 20; on player 2's tile 8, 40, on its own tile 14, 50.
  @Test
  void settingBackAnOpponentNearlyHome_isWorthMoreThanOneWithFarToGo() {
    PawnId opponents = new PawnId("1", 0);
    Positions start = Positions.of(gameState);

    double nearlyHomeSetBack = score.of(start.with(opponents, new PositionKey("3", 12)), "0")
        - score.of(start.with(opponents, new PositionKey("0", 6)), "0");
    double farAwaySetBack = score.of(start.with(opponents, new PositionKey("1", 14)), "0")
        - score.of(start.with(opponents, new PositionKey("2", 8)), "0");

    assertTrue(nearlyHomeSetBack > farAwaySetBack);
  }

  // With exact moves a pawn may not go past a free finish tile, nor past its own pawns in the
  // lane. Player 0's last pawn out, with the other three on finish tiles 17 to 19, can only get
  // onto tile 16. From 4 short of it no card brings it in — the Four walks back — but from 8
  // short an 8 does. So 8 short is the better place, 4 steps further away though it is. Without
  // exact moves a pawn bounces back off a full lane instead, and the plain steps count again.
  @Test
  void withExactMoves_fourShortOfTheLastFreeFinishTile_isWorseThanEightShort() {
    Positions lastPawnOut = Positions.of(gameState)
        .with(new PawnId("0", 0), new PositionKey("0", 17))
        .with(new PawnId("0", 1), new PositionKey("0", 18))
        .with(new PawnId("0", 2), new PositionKey("0", 19));
    PawnId last = new PawnId("0", 3);
    Positions fourShort = lastPawnOut.with(last, new PositionKey("3", 12));
    Positions eightShort = lastPawnOut.with(last, new PositionKey("3", 8));

    gameState.setExactMoveRequired(true);
    PositionScore exact = scoreFor(gameState);
    assertTrue(exact.of(eightShort, "0") > exact.of(fourShort, "0"));

    gameState.setExactMoveRequired(false);
    PositionScore bouncing = scoreFor(gameState);
    assertTrue(bouncing.of(fourShort, "0") > bouncing.of(eightShort, "0"));
  }

  private static PositionScore scoreFor(GameState game) {
    return new PositionScore(new StepsToGo(game), new Track(game), BotWeights.DEFAULT,
        game::teammateOf, game.isExactMoveRequired());
  }

  /**
   * How much player 0's score drops, with its pawn on {@code mine}, when one of player 1's pawns
   * comes out of its nest onto {@code opponent}.
   */
  private double drop(PositionKey mine, PositionKey opponent) {
    return drop(score, gameState, mine, new PawnId("1", 0), opponent);
  }

  /**
   * How much player 0's score drops, with its pawn on {@code mine}, when {@code other} comes out
   * of its nest onto {@code otherTile}.
   */
  private static double drop(PositionScore score, GameState game, PositionKey mine, PawnId other,
                             PositionKey otherTile) {
    Positions before = Positions.of(game).with(new PawnId("0", 0), mine);
    Positions after = before.with(other, otherTile);
    return score.of(before, "0") - score.of(after, "0");
  }
}
