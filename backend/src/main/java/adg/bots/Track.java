package adg.bots;

import adg.keezen.GameState;
import com.adg.openapi.model.PositionKey;

/**
 * The round track the pawns walk: one section of 16 tiles per seat, in seat order. Says how many
 * steps lie between two tiles on it, going the way the pawns go.
 */
public final class Track {

  static final int TILES_PER_SECTION = 16;

  private final GameState gameState;

  public Track(GameState gameState) {
    this.gameState = gameState;
  }

  /** The steps round the whole track. */
  public int length(String anySection) {
    int sections = 1;
    for (String s = gameState.nextPlayerId(anySection);
        !s.equals(anySection);
        s = gameState.nextPlayerId(s)) {
      sections++;
    }
    return sections * TILES_PER_SECTION;
  }

  /** The steps forward from {@code from} to {@code to}, both on the track: 0 to a round less one. */
  public int stepsForward(PositionKey from, PositionKey to) {
    int sectionsAhead = 0;
    for (String s = from.getPlayerId(); !s.equals(to.getPlayerId()); s = gameState.nextPlayerId(s)) {
      sectionsAhead++;
    }
    int steps = sectionsAhead * TILES_PER_SECTION + to.getTileNr() - from.getTileNr();
    int round = length(from.getPlayerId());
    return ((steps % round) + round) % round;
  }
}
