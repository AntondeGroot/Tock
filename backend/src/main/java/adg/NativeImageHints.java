package adg;

import adg.bots.BotWeights;
import adg.bots.TrainedWeights;
import adg.bots.training.TrainingState;
import adg.services.sse.GameStatePush;
import java.util.stream.Stream;
import org.springframework.aot.hint.BindingReflectionHintsRegistrar;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.util.ClassUtils;

/**
 * What a native image of the game needs but can't find by itself: it keeps only the classes and
 * files it sees the code use, and the code below reaches these through JSON or the classpath. The
 * regular build on Java ignores these hints.
 */
class NativeImageHints implements RuntimeHintsRegistrar {

  /** The package of the request and response types generated from the OpenAPI spec. */
  private static final String API_MODELS = "com.adg.openapi.model";

  @Override
  public void registerHints(RuntimeHints hints, ClassLoader classLoader) {
    // Turned into JSON and back by Jackson. Spring finds a controller's types by itself, but not
    // through the interfaces generated from the spec, which declare them; nor the game state pushed
    // over SSE, or the files the bot trainer writes and the bots read.
    Class<?>[] jsonTypes =
        Stream.concat(
                apiModels(classLoader),
                Stream.of(GameStatePush.class, BotWeights.class, TrainingState.class))
            .toArray(Class<?>[]::new);
    new BindingReflectionHintsRegistrar().registerReflectionHints(hints.reflection(), jsonTypes);
    // Read from the classpath by name; without this the bots would quietly play with the
    // hand-set weights.
    hints.resources().registerPattern(TrainedWeights.RESOURCE);
  }

  /** Every class generated from the spec, so a new one needs no change here. */
  private static Stream<Class<?>> apiModels(ClassLoader classLoader) {
    var scanner = new ClassPathScanningCandidateComponentProvider(false);
    scanner.addIncludeFilter((reader, factory) -> true);
    return scanner.findCandidateComponents(API_MODELS).stream()
        .map(model -> ClassUtils.resolveClassName(model.getBeanClassName(), classLoader));
  }
}
