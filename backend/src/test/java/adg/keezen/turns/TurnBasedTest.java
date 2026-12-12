package adg.keezen.turns;

import static com.adg.openapi.model.MoveResult.CAN_MAKE_MOVE;
import static org.junit.Assert.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

import adg.keezen.CardsDeckInterface;
import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.keezen.TestGames;
import adg.keezen.TestMoves;
import adg.keezen.TestPawns;
import adg.keezen.TestTurns;
import adg.processing.ProcessOnSplit;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveRequest;
import com.adg.openapi.model.MoveResponse;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.PawnId;
import com.adg.openapi.model.PositionKey;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import org.junit.Assert;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class TurnBasedTest {

  private MoveResponse moveResponse = new MoveResponse();
  final ArrayList<String> activePlayers = new ArrayList<>();
  HashMap<String, Integer> nrCardsPerPlayer = new HashMap<>();

  private GameState gameState;
  private CardsDeckInterface cardsDeck;

  @BeforeEach
  void setUp() {
    GameSession engine = new GameSession();
    gameState = engine.getGameState();
    cardsDeck = engine.getCardsDeck();

    TestGames.withPlayers(gameState, 3);
    activePlayers.add("0");
    activePlayers.add("1");
    activePlayers.add("2");
  }

  @AfterEach
  void tearDown() {
    gameState.tearDown();
    activePlayers.clear();
    cardsDeck.reset();
    nrCardsPerPlayer = new HashMap<>();
    gameState.stop();
  }

  @Test
  void player1Forfeits_OtherPlayersStillActive() {
    // WHEN
    gameState.processOnForfeit("0");

    // THEN
    activePlayers.remove("0");
    Assertions.assertEquals(activePlayers, gameState.getActivePlayers());
    Assertions.assertEquals(2, gameState.getActivePlayers().size());
  }

  @Test
  void player1Forfeits_Player1NoCards_OthersStillHaveCards() {
    // WHEN
    gameState.processOnForfeit("0");

    // THEN
    HashMap<String, Integer> nrCardsPerPlayer = new HashMap<>();
    nrCardsPerPlayer.put("0", 0);
    nrCardsPerPlayer.put("1", 5);
    nrCardsPerPlayer.put("2", 5);
    assertEquals(nrCardsPerPlayer, cardsDeck.getNrOfCardsPerPlayer());
  }

  @Test
  void player1Forfeits_Player2IsNowPlaying() {
    // WHEN
    gameState.processOnForfeit("0");

    // THEN
    activePlayers.remove("0");
    assertEquals("1", gameState.getPlayerIdTurn());
    assertEquals(activePlayers, gameState.getActivePlayers());
  }

  @Test
  void player1PlaysCard_4_5_5_CardsInTheGame() {
    // WHEN
    TestTurns.playATurn(gameState, cardsDeck, "0");

    // THEN
    HashMap<String, Integer> nrCardsPerPlayer = new HashMap<>();
    nrCardsPerPlayer.put("0", 4);
    nrCardsPerPlayer.put("1", 5);
    nrCardsPerPlayer.put("2", 5);
    assertEquals(nrCardsPerPlayer, cardsDeck.getNrOfCardsPerPlayer());
  }

  @Test
  void player1Forfeits_Player1GetsSkippedInNextTurn() {
    // GIVEN
    gameState.processOnForfeit("0");
    TestTurns.playATurn(gameState, cardsDeck, "1");

    // WHEN
    TestTurns.playATurn(gameState, cardsDeck, "2");

    // THEN
    assertEquals("1", gameState.getPlayerIdTurn());
  }

  @Test
  void allPlayersForfeit_AllPlayersActiveAgain() {
    // WHEN
    gameState.processOnForfeit("0");
    gameState.processOnForfeit("1");
    gameState.processOnForfeit("2");

    // THEN
    Assert.assertEquals(activePlayers, gameState.getActivePlayers());
    Assert.assertEquals(3, gameState.getActivePlayers().size());
  }

  @Test
  void allPlayersForfeit_AllPlayersHave4Cards() {
    // WHEN
    gameState.processOnForfeit("0");
    gameState.processOnForfeit("1");
    gameState.processOnForfeit("2");

    // THEN
    HashMap<String, Integer> nrCardsPerPlayer = new HashMap<>();
    nrCardsPerPlayer.put("0", 4);
    nrCardsPerPlayer.put("1", 4);
    nrCardsPerPlayer.put("2", 4);
    assertEquals(nrCardsPerPlayer, cardsDeck.getNrOfCardsPerPlayer());
  }

  @Test
  void allPlayersForfeit2Rounds_AllPlayersHave4Cards() {
    // WHEN
    for (int i = 0; i < 2; i++) {
      gameState.processOnForfeit("0");
      gameState.processOnForfeit("1");
      gameState.processOnForfeit("2");
    }

    // THEN
    HashMap<String, Integer> nrCardsPerPlayer = new HashMap<>();
    nrCardsPerPlayer.put("0", 4);
    nrCardsPerPlayer.put("1", 4);
    nrCardsPerPlayer.put("2", 4);
    assertEquals(nrCardsPerPlayer, cardsDeck.getNrOfCardsPerPlayer());
  }

  @Test
  void allPlayersForfeit3Rounds_AllPlayersHave5Cards() {
    // WHEN
    for (int i = 0; i < 3; i++) {
      gameState.processOnForfeit("0");
      gameState.processOnForfeit("1");
      gameState.processOnForfeit("2");
    }

    // THEN
    HashMap<String, Integer> nrCardsPerPlayer = new HashMap<>();
    nrCardsPerPlayer.put("0", 5);
    nrCardsPerPlayer.put("1", 5);
    nrCardsPerPlayer.put("2", 5);
    assertEquals(nrCardsPerPlayer, cardsDeck.getNrOfCardsPerPlayer());
  }

  @Test
  void player2Forfeits_WhenPlayer1HasPlayed_Player3WillPlayNext() {
    // GIVEN
    TestTurns.playATurn(gameState, cardsDeck, "0");
    gameState.processOnForfeit("1");
    TestTurns.playATurn(gameState, cardsDeck, "2");

    // WHEN
    TestTurns.playATurn(gameState, cardsDeck, "0");

    // THEN
    assertTrue(cardsDeck.getCardsForPlayer("1").isEmpty());
    assertEquals("2", gameState.getPlayerIdTurn());
  }

  @Test
  void allPlayersExcept1Forfeit_RemainingPlayerKeepsPlayingUntilLastCard() {
    // GIVEN
    gameState.processOnForfeit("0");
    gameState.processOnForfeit("1");

    for (int i = 0; i < 5; i++) {
      // WHEN
      TestTurns.playATurn(gameState, cardsDeck, "2");

      // THEN
      if (i < 4) {
        Assert.assertEquals("playerId turn NOT last round", "2", gameState.getPlayerIdTurn());
        Assert.assertEquals(
            "cards remaining for player 2", 4 - i, cardsDeck.getCardsForPlayer("2").size());
      }
    }
  }

  @Test
  void playersPlayAllTheirCards_ExceptLastPlayer_OnlyLastPlayerIsActive() {
    // GIVEN
    for (int i = 0; i < 4; i++) {
      TestTurns.playATurn(gameState, cardsDeck, "0");
      TestTurns.playATurn(gameState, cardsDeck, "1");
      TestTurns.playATurn(gameState, cardsDeck, "2");
    }

    // WHEN
    TestTurns.playATurn(gameState, cardsDeck, "0");
    TestTurns.playATurn(gameState, cardsDeck, "1");

    // THEN
    assertEquals(List.of("2"), gameState.getActivePlayers());
  }

  @Test
  void players0and2Finished_OnlyPlayer1PlayingAndForfeiting_DoesNotSwitchToWinner() {
    // GIVEN
    ArrayList<String> winners = new ArrayList<>();
    TestPawns.fillFinish(gameState, "0");
    gameState.checkForWinners(winners);
    TestPawns.fillFinish(gameState, "2");
    gameState.checkForWinners(winners);

    // WHEN
    gameState.processOnForfeit("0");
    TestTurns.playRemainingCards(gameState, cardsDeck, "1");
    gameState.processOnForfeit("2");

    // THEN
    assertEquals("1", gameState.getPlayerIdTurn());
    gameState.processOnForfeit("1");
    assertEquals("1", gameState.getPlayerIdTurn());
    gameState.processOnForfeit("1");
    assertEquals("1", gameState.getPlayerIdTurn());
    gameState.processOnForfeit("1");
    assertEquals("1", gameState.getPlayerIdTurn());
  }

  @Test
  void players1Starts_WhenPlayer1PlaysLastCard_Player2ShouldPlay_Bugfix() {
    // GIVEN
    gameState.setPlayerIdTurn("1");
    for (int i = 0; i < 4; i++) {
      TestTurns.playATurn(gameState, cardsDeck, "1");
      TestTurns.playATurn(gameState, cardsDeck, "2");
      TestTurns.playATurn(gameState, cardsDeck, "0");
    }

    // WHEN
    TestTurns.playATurn(gameState, cardsDeck, "1");

    // THEN
    Assertions.assertEquals("2", gameState.getPlayerIdTurn());
  }

  @Test
  void players2Starts_WhenPlayer2PlaysLastCard_Player0ShouldPlay_Bugfix() {
    // GIVEN
    gameState.setPlayerIdTurn("2");
    for (int i = 0; i < 4; i++) {
      TestTurns.playATurn(gameState, cardsDeck, "2");
      TestTurns.playATurn(gameState, cardsDeck, "0");
      TestTurns.playATurn(gameState, cardsDeck, "1");
    }

    // WHEN
    TestTurns.playATurn(gameState, cardsDeck, "2");

    // THEN
    Assertions.assertEquals("0", gameState.getPlayerIdTurn());
  }

  @Test
  void players2Starts_WhenPlayer2PlaysLastCard_AndPlayer0Forfeits_Player1ShouldPlay() {
    // GIVEN
    gameState.setPlayerIdTurn("2");
    for (int i = 0; i < 4; i++) {
      TestTurns.playATurn(gameState, cardsDeck, "2");
      TestTurns.playATurn(gameState, cardsDeck, "0");
      TestTurns.playATurn(gameState, cardsDeck, "1");
    }

    // WHEN
    TestTurns.playATurn(gameState, cardsDeck, "2");
    gameState.processOnForfeit("0");

    // THEN
    Assertions.assertEquals("1", gameState.getPlayerIdTurn());
  }

  @Test
  void players0Starts_WhenPlayer0and2Forfeit_Player1PlaysLastCard_Player1ShouldPlay_bugfix() {
    // GIVEN
    gameState.setPlayerIdTurn("0");
    gameState.processOnForfeit("0");
    TestTurns.playATurn(gameState, cardsDeck, "1");
    gameState.processOnForfeit("2");

    for (int i = 0; i < 3; i++) {
      TestTurns.playATurn(gameState, cardsDeck, "1");
    }

    // WHEN send last card
    TestTurns.playATurn(gameState, cardsDeck, "1");

    // THEN
    Assertions.assertEquals("1", gameState.getPlayerIdTurn());
  }

  @Test
  void oneRound_player0LastPlayer_nextPlayer1() {
    // GIVEN
    TestGames.withPlayers(gameState, 3);

    // WHEN
    TestTurns.playATurn(gameState, cardsDeck, "0");
    gameState.forfeitPlayer("1");
    gameState.forfeitPlayer("2");
    TestTurns.playRemainingCards(gameState, cardsDeck, "0");

    // THEN
    assertEquals("1", gameState.getPlayerIdTurn());
  }

  @Test
  void oneRound_player1LastPlayer_nextPlayer1() {
    // GIVEN
    TestGames.withPlayers(gameState, 3);

    // WHEN
    TestTurns.playATurn(gameState, cardsDeck, "0");
    TestTurns.playATurn(gameState, cardsDeck, "1");
    gameState.forfeitPlayer("2");
    gameState.forfeitPlayer("0");
    TestTurns.playRemainingCards(gameState, cardsDeck, "1");

    // THEN
    assertEquals("1", gameState.getPlayerIdTurn());
  }

  @Test
  void oneRound_player2LastPlayer_nextPlayer1_Forfeit() {
    // GIVEN
    TestGames.withPlayers(gameState, 3);

    // WHEN
    gameState.forfeitPlayer("0");
    gameState.forfeitPlayer("1");
    gameState.forfeitPlayer("2");

    // THEN
    assertEquals("1", gameState.getPlayerIdTurn());
  }

  @Test
  void oneRound_player2LastPlayer_nextPlayer1_byPlaying() {
    // GIVEN
    TestGames.withPlayers(gameState, 3);

    // WHEN
    gameState.forfeitPlayer("0");
    gameState.forfeitPlayer("1");
    TestTurns.playRemainingCards(gameState, cardsDeck, "2");
    // THEN
    assertEquals("1", gameState.getPlayerIdTurn());
  }

  @Test
  void twoRounds_player0LastPlayer_nextPlayer2() {
    // GIVEN
    TestGames.withPlayers(gameState, 3);

    // WHEN round 1
    gameState.forfeitPlayer("0");
    gameState.forfeitPlayer("1");
    gameState.forfeitPlayer("2");
    // WHEN round 2
    gameState.forfeitPlayer("1");
    gameState.forfeitPlayer("2");
    TestTurns.playRemainingCards(gameState, cardsDeck, "0");

    // THEN
    assertEquals("2", gameState.getPlayerIdTurn());
  }

  @Test
  void twoRounds_player1LastPlayer_nextPlayer2() {
    // GIVEN
    TestGames.withPlayers(gameState, 3);

    // WHEN round 1
    gameState.forfeitPlayer("0");
    gameState.forfeitPlayer("1");
    gameState.forfeitPlayer("2");
    // WHEN round 2
    TestTurns.playATurn(gameState, cardsDeck, "1");
    gameState.forfeitPlayer("2");
    gameState.forfeitPlayer("0");
    TestTurns.playRemainingCards(gameState, cardsDeck, "1");

    // THEN
    assertEquals("2", gameState.getPlayerIdTurn());
  }

  @Test
  void twoRounds_player2LastPlayer_nextPlayer2() {
    // GIVEN
    TestGames.withPlayers(gameState, 3);

    // WHEN round 1
    gameState.forfeitPlayer("0");
    gameState.forfeitPlayer("1");
    gameState.forfeitPlayer("2");
    // WHEN round 2
    gameState.forfeitPlayer("1");
    TestTurns.playATurn(gameState, cardsDeck, "2");
    gameState.forfeitPlayer("0");
    TestTurns.playRemainingCards(gameState, cardsDeck, "2");
    // THEN
    assertEquals("2", gameState.getPlayerIdTurn());
  }

  @Test
  void threeRounds_player0LastPlayer_nextPlayer0() {
    // GIVEN
    TestGames.withPlayers(gameState, 3);

    // WHEN round 1
    gameState.forfeitPlayer("0");
    gameState.forfeitPlayer("1");
    gameState.forfeitPlayer("2");
    // WHEN round 2
    gameState.forfeitPlayer("1");
    gameState.forfeitPlayer("2");
    gameState.forfeitPlayer("0");
    // WHEN round 3
    gameState.forfeitPlayer("2");
    TestTurns.playATurn(gameState, cardsDeck, "0");
    gameState.forfeitPlayer("1");
    TestTurns.playRemainingCards(gameState, cardsDeck, "0");

    // THEN
    assertEquals("0", gameState.getPlayerIdTurn());
  }

  @Test
  void threeRounds_player1LastPlayer_nextPlayer0() {
    // GIVEN
    TestGames.withPlayers(gameState, 3);

    // WHEN round 1
    gameState.forfeitPlayer("0");
    gameState.forfeitPlayer("1");
    gameState.forfeitPlayer("2");
    // WHEN round 2
    gameState.forfeitPlayer("1");
    gameState.forfeitPlayer("2");
    gameState.forfeitPlayer("0");
    // WHEN round 3
    gameState.forfeitPlayer("2");
    gameState.forfeitPlayer("0");
    TestTurns.playRemainingCards(gameState, cardsDeck, "1");

    // THEN
    assertEquals("0", gameState.getPlayerIdTurn());
  }

  @Test
  void threeRounds_player2LastPlayer_nextPlayer0() {
    /// GIVEN
    TestGames.withPlayers(gameState, 3);

    // WHEN round 1
    gameState.forfeitPlayer("0");
    gameState.forfeitPlayer("1");
    gameState.forfeitPlayer("2");
    // WHEN round 2
    gameState.forfeitPlayer("1");
    gameState.forfeitPlayer("2");
    gameState.forfeitPlayer("0");
    // WHEN round 3
    TestTurns.playATurn(gameState, cardsDeck, "2");
    gameState.forfeitPlayer("0");
    gameState.forfeitPlayer("1");
    TestTurns.playRemainingCards(gameState, cardsDeck, "2");

    // THEN
    assertEquals("0", gameState.getPlayerIdTurn());
  }

  @Test
  void test_whenSplitIsPlayed_nextPlayerIs() {
    /// GIVEN
    TestGames.withPlayers(gameState, 3);
    // send a valid move for the wrong player
    Pawn pawn1 =
        new Pawn().playerId("0").pawnId(new PawnId("0", 1)).currentTileId(new PositionKey("0", 6));
    Pawn pawn2 =
        new Pawn().playerId("0").pawnId(new PawnId("0", 2)).currentTileId(new PositionKey("0", 0));
    TestPawns.place(gameState, pawn1);
    TestPawns.place(gameState, pawn2);
    // fake a valid card
    Card card = new Card().suit(0).value(7).uuid(999);
    // replace a card from the players hand with this card
    cardsDeck.giveCardToPlayerForTesting("0", card);

    MoveRequest moveMessage = TestMoves.split(pawn1, 3, pawn2, 4, card);
    // process
    MoveResponse moveResponse = new MoveResponse();
    ProcessOnSplit.process(gameState, moveMessage, moveResponse);

    assertEquals(CAN_MAKE_MOVE, moveResponse.getResult());
    assertEquals("1", gameState.getPlayerIdTurn());
  }

  @Test
  void ThreeRoundsArePlayed_NumberOfUniqueCards_39_bugfix() {
    // I discovered that not enough kings and aces were given

    // GIVEN, WHEN
    ArrayList<Card> cards = new ArrayList<>();
    for (int i = 0; i < 3; i++) {
      gameState.setPlayerIdTurn("0");
      cards.addAll(cardsDeck.getCardsForPlayer("0"));
      gameState.processOnForfeit("0");
      cards.addAll(cardsDeck.getCardsForPlayer("1"));
      gameState.processOnForfeit("1");
      cards.addAll(cardsDeck.getCardsForPlayer("2"));
      gameState.processOnForfeit("2");
    }

    // THEN
    HashSet<Card> cardSet = new HashSet<>(cards);
    assertEquals(13 * 3, cards.size());
    assertEquals(13 * 3, cardSet.size());
  }
}
