package adg.keezen;

import com.adg.openapi.model.Player;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The bots at a table — computer players: how many the room asked for, and which players they
 * are. They join as ordinary players — the game plays them by the same rules — and only the part
 * that takes their turns needs to know who they are. People see them as "Computer 1", "Computer
 * 2", ….
 */
final class BotPlayers {

  private int count;
  private final Set<String> ids = new HashSet<>();

  void setCount(int count) {
    this.count = count;
  }

  /**
   * The bots to seat: "Computer 1", "Computer 2", …, each with the next of {@code pictures}
   * (robot faces the room hands out) as its profile picture, or none once they run out. No more
   * than {@code freeSeats}: neither the room nor the table grows past its size for them. Each gets
   * an id no one at the table has — "bot-1", "bot-2", … unless a person happens to have that one.
   */
  List<Player> create(List<Integer> pictures, int freeSeats, Predicate<String> idTaken) {
    List<Player> bots = new ArrayList<>();
    int nextId = 1;
    for (int n = 1; n <= Math.min(count, freeSeats); n++) {
      while (idTaken.test("bot-" + nextId)) nextId++;
      Player bot = new Player("bot-" + nextId++, "Computer " + n);
      if (n <= pictures.size()) bot.setProfilePic(String.valueOf(pictures.get(n - 1)));
      bots.add(bot);
      ids.add(bot.getId());
    }
    return bots;
  }

  /** How many bots would be seated with {@code freeSeats} left: the asked-for number, at most. */
  int toSeat(int freeSeats) {
    return Math.min(count, freeSeats);
  }

  boolean isBot(String playerId) {
    return ids.contains(playerId);
  }
}
