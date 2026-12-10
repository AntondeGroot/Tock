package adg.bots;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import tools.jackson.databind.json.JsonMapper;

/**
 * The weights the bots play with, as training left them: saved as a small JSON file, which goes
 * into the resources ({@value #RESOURCE}) once a training run is done. Without that file the bots
 * play with the hand-set {@link BotWeights#DEFAULT}.
 */
public final class TrainedWeights {

  /** Where the trained weights live on the classpath. */
  public static final String RESOURCE = "bots/trained-weights.json";

  private static final JsonMapper JSON = JsonMapper.builder().build();

  private TrainedWeights() {}

  /** The weights the bots play real games with: the trained ones, or the hand-set ones. */
  public static BotWeights forGames() {
    return fromClasspath(RESOURCE);
  }

  /** The weights in the classpath resource {@code name}, or {@link BotWeights#DEFAULT} without. */
  static BotWeights fromClasspath(String name) {
    try (InputStream in = TrainedWeights.class.getClassLoader().getResourceAsStream(name)) {
      return in == null ? BotWeights.DEFAULT : JSON.readValue(in, BotWeights.class);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  public static void save(BotWeights weights, Path file) {
    JSON.writerWithDefaultPrettyPrinter().writeValue(file.toFile(), weights);
  }

  public static BotWeights load(Path file) {
    return JSON.readValue(file.toFile(), BotWeights.class);
  }
}
