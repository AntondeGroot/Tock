package adg.bots.training.run;

import static com.adg.openapi.model.MoveResult.CAN_MAKE_MOVE;
import static com.adg.openapi.model.TempMessageType.MAKE_MOVE;

import adg.bots.BotWeights;
import adg.bots.HandPlan;
import adg.bots.Positions;
import adg.keezen.CardsDeck;
import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.processing.MoveDispatch;
import adg.processing.legal.ForfeitDispatch;
import adg.processing.legal.LegalMoves.LegalMove;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.MoveResponse;
import com.adg.openapi.model.Player;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Plays a whole game between bots, on its own: no server, no pauses, no one watching. Each seat is
 * a bot with its own weights, choosing as the bots in a real game do ({@link HandPlan}), and every
 * move and forfeit goes through the game's own rules. For training weights by letting bots play.
 *
 * <p>The game is played until its first winner: the first player to have all their pawns home.
 * That decides who won; the places after it do not matter for training.
 */
public final class GameSimulator {

  private final int maxTurns;

  /** @param maxTurns how many turns a game may take before it is called off without a winner */
  public GameSimulator(int maxTurns) {
    this.maxTurns = maxTurns;
  }

  /** How a simulated game went, and where it left every pawn. */
  public record Result(String winner, int turns, int refused, Positions end) {}

  /** Play a game with one bot per entry of {@code seats}, each with those weights. */
  public Result play(List<BotWeights> seats) {
    return play(seats, ThreadLocalRandom.current().nextLong());
  }

  /**
   * Play the game {@code seed} deals, with one bot per entry of {@code seats}: the same seed and
   * seats give the same game, move for move.
   */
  public Result play(List<BotWeights> seats, long seed) {
    GameSession session = new GameSession(new CardsDeck(new Random(seed)));
    GameState game = session.getGameState();
    for (int seat = 0; seat < seats.size(); seat++) {
      game.addPlayer(new Player(id(seat), "Bot " + seat));
    }
    game.start(false);
    List<HandPlan> plans = seats.stream().map(HandPlan::new).toList();

    int turns = 0;
    int refused = 0;
    while (game.getWinners().isEmpty() && turns < maxTurns) {
      String botId = game.getPlayerIdTurn();
      if (!playTurn(session, botId, plans.get(seatOf(botId)))) refused++;
      turns++;
    }
    String winner = game.getWinners().isEmpty() ? null : game.getWinners().getFirst();
    return new Result(winner, turns, refused, Positions.of(game));
  }

  /** The bot's move, or its forfeit; false if the game refused it. */
  private static boolean playTurn(GameSession session, String botId, HandPlan plan) {
    GameState game = session.getGameState();
    List<Card> hand = List.copyOf(session.getCardsDeck().getCardsForPlayer(botId));
    Optional<LegalMove> move = plan.of(game, botId, hand);
    if (move.isEmpty()) {
      return ForfeitDispatch.forfeit(session, botId) == ForfeitDispatch.Outcome.FORFEITED;
    }
    MoveResponse response =
        MoveDispatch.dispatch(game, botId, move.get().toRequest(botId, MAKE_MOVE));
    return response != null && CAN_MAKE_MOVE.equals(response.getResult());
  }

  private static String id(int seat) {
    return "seat-" + seat;
  }

  private static int seatOf(String botId) {
    return Integer.parseInt(botId.substring("seat-".length()));
  }
}
