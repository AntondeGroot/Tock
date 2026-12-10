package adg.keezen.UnitTests;

import static org.junit.jupiter.api.Assertions.*;

import adg.keezen.GameOptionTranslations;
import adg.keezen.GameSession;
import adg.keezen.GameState;
import adg.keezen.KeezenGameOptions;
import com.adg.openapi.model.GameOption;
import com.adg.openapi.model.Player;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class KeezenGameOptionsTest {

  private GameState gameState;

  @BeforeEach
  void setUp() {
    gameState = new GameSession().getGameState();
  }

  // ── all() ─────────────────────────────────────────────────────────────────

  @Test
  void all_returnsSevenOptions() {
    assertEquals(7, KeezenGameOptions.all().size());
  }

  // A room chooses how many computer players join: a whole number, none unless asked for, and at
  // most seven — one person and seven computers fill the largest table. Like every option, its
  // name and explanation are there in each language the room can be shown in.
  @Test
  void all_offersComputerPlayers_fromNoneToSeven_inEveryLanguage() {
    GameOption bots = KeezenGameOptions.all().stream()
        .filter(o -> "botCount".equals(o.getKey()))
        .findFirst()
        .orElseThrow();

    assertEquals(GameOption.TypeEnum.INTEGER, bots.getType());
    assertEquals("0", bots.getDefaultValue());
    assertEquals(0, bots.getMinValue());
    assertEquals(7, bots.getMaxValue());
    for (String language : java.util.List.of("nl", "de", "fr", "nb", "it")) {
      String label = GameOptionTranslations.resolve(bots.getLabelKey(), bots.getLabel(), language);
      String description =
          GameOptionTranslations.resolve(bots.getDescriptionKey(), bots.getDescription(), language);
      assertNotEquals(bots.getLabel(), label, language);
      assertNotEquals(bots.getDescription(), description, language);
    }
  }

  @Test
  void all_containsTeamPlay() {
    boolean found = KeezenGameOptions.all().stream()
        .anyMatch(o -> "teamPlay".equals(o.getKey()));
    assertTrue(found);
  }

  @Test
  void all_containsTeamCardTrade() {
    boolean found = KeezenGameOptions.all().stream()
        .anyMatch(o -> "teamCardTrade".equals(o.getKey()));
    assertTrue(found);
  }

  @Test
  void all_containsExactMoveRequired() {
    boolean found = KeezenGameOptions.all().stream()
        .anyMatch(o -> "exactMoveRequired".equals(o.getKey()));
    assertTrue(found);
  }

  @Test
  void all_containsMustPlayIfPossible() {
    boolean found = KeezenGameOptions.all().stream()
        .anyMatch(o -> "mustPlayIfPossible".equals(o.getKey()));
    assertTrue(found);
  }

  @Test
  void all_optionsHaveLabelsAndDescriptions() {
    for (GameOption option : KeezenGameOptions.all()) {
      assertNotNull(option.getLabel(), "Option " + option.getKey() + " should have a label");
      assertNotNull(option.getDescription(), "Option " + option.getKey() + " should have a description");
    }
  }

  // ── apply() null / empty guards ───────────────────────────────────────────

  @Test
  void apply_nullOptions_doesNothing() {
    assertDoesNotThrow(() -> KeezenGameOptions.apply(gameState, null));
  }

  @Test
  void apply_emptyOptions_doesNothing() {
    assertDoesNotThrow(() -> KeezenGameOptions.apply(gameState, Map.of()));
  }

  // ── exactMoveRequired ─────────────────────────────────────────────────────

  @Test
  void apply_exactMoveRequired_stringTrue_setsTrue() {
    KeezenGameOptions.apply(gameState, Map.of("exactMoveRequired", "true"));
    assertTrue(gameState.isExactMoveRequired());
  }

  @Test
  void apply_exactMoveRequired_stringFalse_setsFalse() {
    gameState.setExactMoveRequired(true);
    KeezenGameOptions.apply(gameState, Map.of("exactMoveRequired", "false"));
    assertFalse(gameState.isExactMoveRequired());
  }

  @Test
  void apply_exactMoveRequired_booleanTrue_setsTrue() {
    KeezenGameOptions.apply(gameState, Map.of("exactMoveRequired", Boolean.TRUE));
    assertTrue(gameState.isExactMoveRequired());
  }

  @Test
  void apply_exactMoveRequired_booleanFalse_setsFalse() {
    gameState.setExactMoveRequired(true);
    KeezenGameOptions.apply(gameState, Map.of("exactMoveRequired", Boolean.FALSE));
    assertFalse(gameState.isExactMoveRequired());
  }

  // ── mustPlayIfPossible ────────────────────────────────────────────────────

  @Test
  void apply_mustPlayIfPossible_stringTrue_setsTrue() {
    KeezenGameOptions.apply(gameState, Map.of("mustPlayIfPossible", "true"));
    assertTrue(gameState.isMustPlayIfPossible());
  }

  @Test
  void apply_mustPlayIfPossible_stringFalse_setsFalse() {
    gameState.setMustPlayIfPossible(true);
    KeezenGameOptions.apply(gameState, Map.of("mustPlayIfPossible", "false"));
    assertFalse(gameState.isMustPlayIfPossible());
  }

  @Test
  void apply_mustPlayIfPossible_booleanTrue_setsTrue() {
    KeezenGameOptions.apply(gameState, Map.of("mustPlayIfPossible", Boolean.TRUE));
    assertTrue(gameState.isMustPlayIfPossible());
  }

  // ── cannotMoveOutOfFinish ─────────────────────────────────────────────────

  @Test
  void apply_cannotMoveOutOfFinish_stringTrue_setsTrue() {
    KeezenGameOptions.apply(gameState, Map.of("cannotMoveOutOfFinish", "true"));
    assertTrue(gameState.isCannotMoveOutOfFinish());
  }

  // ── twoPlayersOnFourSeats ─────────────────────────────────────────────────

  @Test
  void apply_twoPlayersOnFourSeats_stringTrue_setsTrue() {
    KeezenGameOptions.apply(gameState, Map.of("twoPlayersOnFourSeats", "true"));
    assertTrue(gameState.isTwoPlayersOnFourSeats());
  }

  // ── default / unknown key ─────────────────────────────────────────────────

  @Test
  void apply_unknownKey_doesNotThrow() {
    assertDoesNotThrow(() -> KeezenGameOptions.apply(gameState, Map.of("unknownOption", "value")));
  }

  // ── toBoolean: non-Boolean non-String value → false ───────────────────────

  @Test
  void apply_integerValue_treatedAsFalse() {
    gameState.setExactMoveRequired(true);
    KeezenGameOptions.apply(gameState, Map.of("exactMoveRequired", 42));
    assertFalse(gameState.isExactMoveRequired());
  }

  // Asked for two computer players, a game with two people seats them too when it starts: four
  // players, two of them "Computer 1" and "Computer 2", each wearing a different one of the robot
  // faces the room hands out. Seats are shuffled at the start, so where they sit is left open.
  @Test
  void twoBots_joinTheTableAtTheStart_eachWithItsOwnRobotFace() {
    KeezenGameOptions.apply(gameState, Map.of("botCount", 2));
    gameState.addPlayer(new Player("anna", "Anna"));
    gameState.addPlayer(new Player("bram", "Bram"));

    gameState.seatBots(List.of(40, 41), 8);
    gameState.start();

    assertEquals(4, gameState.getNrPlayers());
    Map<String, String> computers = gameState.getPlayers().stream()
        .filter(p -> gameState.isBot(p.getId()))
        .collect(java.util.stream.Collectors.toMap(Player::getName, Player::getProfilePic));
    assertEquals(Map.of("Computer 1", "40", "Computer 2", "41"), computers);
  }

  // The robot faces come with the request that starts the game; a caller that sends none — an
  // older room, or a test — still gets its bots. They just have no picture, as a person who never
  // picked one has none either.
  @Test
  void botsJoinWithoutAPicture_whenTheStartBringsNone() {
    KeezenGameOptions.apply(gameState, Map.of("botCount", 2));
    gameState.addPlayer(new Player("anna", "Anna"));

    gameState.seatBots(List.of(), 8);
    gameState.start();

    List<Player> bots = gameState.getPlayers().stream()
        .filter(p -> gameState.isBot(p.getId()))
        .toList();
    assertEquals(2, bots.size());
    assertTrue(bots.stream().allMatch(p -> p.getProfilePic() == null));
  }

  // The largest table seats eight. Six people asking for seven bots get two: the table is full
  // with "Computer 1" and "Computer 2", and the bots that did not fit are not players at all. A
  // room set to fewer seats keeps its own size too: two people in a room for four, asking for
  // three bots, get two.
  @Test
  void botsOnlyFillTheFreeSeats_ofTheTableAndOfTheRoom() {
    KeezenGameOptions.apply(gameState, Map.of("botCount", 7));
    for (int i = 0; i < 6; i++) gameState.addPlayer(new Player("person" + i, "Person " + i));

    gameState.seatBots(List.of(40, 41, 42, 43, 44, 45, 46), 8);
    gameState.start();

    assertEquals(8, gameState.getNrPlayers());
    List<String> bots = gameState.getPlayers().stream()
        .filter(p -> gameState.isBot(p.getId()))
        .map(Player::getName)
        .sorted()
        .toList();
    assertEquals(List.of("Computer 1", "Computer 2"), bots);
    assertFalse(gameState.isBot("bot-3"));

    GameState roomForFour = new GameSession().getGameState();
    KeezenGameOptions.apply(roomForFour, Map.of("botCount", 3));
    roomForFour.addPlayer(new Player("anna", "Anna"));
    roomForFour.addPlayer(new Player("bram", "Bram"));
    roomForFour.seatBots(List.of(40, 41, 42), 4);
    assertEquals(4, roomForFour.getNrPlayers());
  }

  // Which players are bots is told by who was seated as one, not by the look of an id: a person
  // whose id happens to be "bot-1" stays a person, and the bot still joins — under an id that is
  // free — rather than being turned away as a second "bot-1".
  @Test
  void aPersonWhoseIdLooksLikeABots_staysAPerson_andTheBotStillJoins() {
    KeezenGameOptions.apply(gameState, Map.of("botCount", 1));
    gameState.addPlayer(new Player("bot-1", "Bo"));

    gameState.seatBots(List.of(40), 8);
    gameState.start();

    assertEquals(2, gameState.getNrPlayers());
    assertFalse(gameState.isBot("bot-1"));
    Player bot = gameState.getPlayers().stream()
        .filter(p -> !p.getId().equals("bot-1"))
        .findFirst()
        .orElseThrow();
    assertTrue(gameState.isBot(bot.getId()));
    assertEquals("Computer 1", bot.getName());
  }

  // In team play bots are seated and paired like anyone else: each player teams up with the one
  // opposite. With two people and two bots, seated in the order they came, the people sit side by
  // side — so each has a bot for a teammate, and the bots play for the people's teams.
  @Test
  void inTeamPlay_botsArePairedLikeAnyoneElse_soAPersonCanHaveABotForATeammate() {
    KeezenGameOptions.apply(gameState, Map.of("botCount", 2, "teamPlay", true));
    gameState.addPlayer(new Player("anna", "Anna"));
    gameState.addPlayer(new Player("bram", "Bram"));

    gameState.seatBots(List.of(40, 41), 8);
    gameState.start(false);

    assertTrue(gameState.isBot(gameState.teammateOf("anna")));
    assertTrue(gameState.isBot(gameState.teammateOf("bram")));
    assertEquals(Set.of("anna", "bram"), Set.of(
        gameState.teammateOf(gameState.teammateOf("anna")),
        gameState.teammateOf(gameState.teammateOf("bram"))));
  }
}
