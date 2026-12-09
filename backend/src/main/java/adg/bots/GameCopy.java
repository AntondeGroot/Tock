package adg.bots;

import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.util.PlayerStatus;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.Pawn;
import com.adg.openapi.model.Player;
import java.util.Comparator;
import java.util.List;

/**
 * A scratch copy of a game, for a computer player to try moves on: the same players in the same
 * seats, the same options, the pawns where they stand, and the bot's own hand, with the bot on
 * turn. Moves made on it go through the same rules as in the real game, which it never touches.
 *
 * <p>Only what the bot can know is copied: the other players' hands are not, and are whatever
 * the copy happens to deal them.
 */
public final class GameCopy {

  private GameCopy() {}

  /** A copy of {@code real} with {@code botId} on turn holding {@code hand}. */
  public static GameSession of(GameState real, String botId, List<Card> hand) {
    GameSession copy = new GameSession();
    GameState game = copy.getGameState();
    game.setExactMoveRequired(real.isExactMoveRequired());
    game.setMustPlayIfPossible(real.isMustPlayIfPossible());
    game.setCannotMoveOutOfFinish(real.isCannotMoveOutOfFinish());
    game.setTwoPlayersOnFourSeats(real.isTwoPlayersOnFourSeats());
    game.setTeamPlay(real.isTeamPlay());
    game.setTeamCardTrade(real.isTeamCardTrade());
    // In seat order, so the copy seats them alike; empty seats are seated again at the start.
    real.getPlayers().stream()
        .filter(p -> !PlayerStatus.isPlaceholder(p))
        .sorted(Comparator.comparing(Player::getPlayerInt))
        .forEach(p -> game.addPlayer(new Player(p.getId(), p.getName())));
    game.start(false);
    // Each pawn's tile is copied onto the copy's own pawn: no pawn is shared with the real game.
    for (Pawn pawn : real.getPawns()) {
      game.movePawn(pawn);
    }
    copy.getCardsDeck().setHandForTesting(botId, List.copyOf(hand));
    game.setPlayerIdTurn(botId);
    return copy;
  }
}
