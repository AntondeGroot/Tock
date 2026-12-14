package adg.bots.training.run;

import static org.junit.jupiter.api.Assertions.assertEquals;

import adg.bots.training.run.TrainBots.Options;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

/** {@link TrainBots}: the trainer's command line, as the service on the Raspberry Pi gives it. */
class TrainBotsTest {

  // keezen-trainer.service starts the trainer with this command line, filled in by start.sh. A
  // duration is days, hours or minutes. The weights to start from are found in the run's folder,
  // where start.sh puts them; without them, a run starts from the hand-made weights.
  @Test
  void theServicesCommandLine_isReadIntoTheRunsOptions() {
    Options threeDays = Options.parse(("--dir /opt/keezen-trainer --for 3d --deals 50 --threads 2"
        + " --yardstick-every 25 --yardstick-deals 200 --start-from start-weights.json")
        .split(" "));
    assertEquals(new Options(Path.of("/opt/keezen-trainer"), Duration.ofDays(3), 50, 2, 25, 200,
        Optional.of(Path.of("/opt/keezen-trainer/start-weights.json")), OptionalInt.empty()),
        threeDays);

    Options twelveHours = Options.parse(("--dir /opt/keezen-trainer --for 12h --deals 50"
        + " --threads 2 --yardstick-every 25 --yardstick-deals 200").split(" "));
    assertEquals(Duration.ofHours(12), twelveHours.duration());
    assertEquals(Optional.empty(), twelveHours.startFrom());

    Options ninetyMinutes = Options.parse(("--dir /opt/keezen-trainer --for 90m --deals 50"
        + " --threads 2 --yardstick-every 25 --yardstick-deals 200").split(" "));
    assertEquals(Duration.ofMinutes(90), ninetyMinutes.duration());
  }

  // A challenger that wins its quick match takes over only when it also wins a longer one
  // (ConfirmedMatch): half the quick matches between nearly equal bots are won by luck. start.sh
  // says how long the longer match is. Without it, as in runs started before, the quick match
  // decides on its own.
  @Test
  void theMatchThatBacksUpAQuickWin_isAsLongAsTheCommandLineSays() {
    String run = "--dir /opt/keezen-trainer --for 7d --deals 50 --threads 2"
        + " --yardstick-every 25 --yardstick-deals 200";

    Options confirmed = Options.parse((run + " --confirm-deals 200").split(" "));
    assertEquals(OptionalInt.of(200), confirmed.confirmDeals());

    Options unconfirmed = Options.parse(run.split(" "));
    assertEquals(OptionalInt.empty(), unconfirmed.confirmDeals());
  }
}
