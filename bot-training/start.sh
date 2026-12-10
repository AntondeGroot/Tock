#!/bin/bash
# Starts a new bot training run on the Raspberry Pi.
#
#   bot-training/start.sh 3d                  train for 3 days (also: 12h, 90m)
#   bot-training/start.sh 3d --from-default   start from the hand-made weights, not the last run's
#   bot-training/start.sh 3d --replace        stop a run that is still going, and start anew
#
# A new run starts from the previous run's best measured weights (play-weights.json, what games
# play with), or else from the weights it ended with, so the runs add up. The previous run's files
# are kept on the Pi in /opt/keezen-trainer/runs/<date>/. play-weights.json also stays where it is,
# so games keep playing with it until the new run measures better.
# Follow it with bot-training/check.sh, or live: ssh my-pi journalctl -u keezen-trainer -f
set -euo pipefail
cd "$(dirname "$0")/.."

DURATION=""
FROM_DEFAULT=false
REPLACE=false
for arg in "$@"; do
  case "$arg" in
    --from-default) FROM_DEFAULT=true ;;
    --replace) REPLACE=true ;;
    [0-9]*[dhm]) DURATION="$arg" ;;
    *) echo "unknown argument: $arg"; exit 1 ;;
  esac
done
[ -n "$DURATION" ] || { echo "usage: $0 <duration, e.g. 3d or 12h> [--from-default] [--replace]"; exit 1; }

# How hard it trains. A deal is played twice (seats swapped), so a generation is 2×DEALS games;
# the yardstick (best weights against the hand-made ones, on the same deals every time) is what
# the graph shows. On the Pi a two-bot game takes roughly 3 s, on two threads about 1.5 s.
DEALS=50
THREADS=2
YARDSTICK_EVERY=25
YARDSTICK_DEALS=200
# A challenger that wins its 2×DEALS games must win 2×CONFIRM_DEALS more before it takes over:
# about half the quick matches between nearly equal bots are won by luck alone.
CONFIRM_DEALS=200

DIR=/opt/keezen-trainer

echo "🔌 Checking SSH to the Pi..."
source bot-training/pi-target.sh

if $SSH "systemctl is-active --quiet keezen-trainer"; then
  if ! $REPLACE; then
    echo "⏳ A training run is still going. Check it with bot-training/check.sh,"
    echo "   or stop it and start anew with: $0 $DURATION --replace"
    exit 1
  fi
  echo "🛑 Stopping the run that is still going (its progress so far is kept)..."
  $SSH "sudo systemctl stop keezen-trainer"
fi

echo "🔨 Building the trainer (no tests: run them with mvn verify first if the code changed)..."
mvn -B -q -pl backend -am -Penv-angular -DskipTests package
WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT
( cd "$WORK" && unzip -q "$OLDPWD/backend/target/tock-exec.war" 'WEB-INF/classes/*' 'WEB-INF/lib/*' 'WEB-INF/lib-provided/*' \
  && tar czf trainer.tgz WEB-INF )

echo "📦 Copying it to the Pi..."
$SCP "$WORK/trainer.tgz" bot-training/keezen-trainer.service "$TARGET:/home/ubuntu/"

echo "🗂️  Putting the previous run aside and installing..."
$SSH "set -e
  sudo mkdir -p $DIR && sudo chown ubuntu:ubuntu $DIR && cd $DIR
  START_FROM=''
  if [ -f state.json ]; then
    OLD=runs/\$(date +%Y-%m-%d-%H%M)
    mkdir -p \$OLD
    mv state.json progress.csv yardstick.csv report.txt trained-weights.json \$OLD/ 2>/dev/null || true
    [ -f play-weights.json ] && cp play-weights.json \$OLD/
    for BEST in \$OLD/play-weights.json \$OLD/trained-weights.json; do
      if ! $FROM_DEFAULT && [ -f \$BEST ]; then
        cp \$BEST start-weights.json
        START_FROM='--start-from start-weights.json'
        echo \"Starting from \$BEST\"
        break
      fi
    done
  fi
  rm -rf app && mkdir app && tar xzf /home/ubuntu/trainer.tgz -C app && rm /home/ubuntu/trainer.tgz
  printf 'DURATION=%s\nDEALS=%s\nTHREADS=%s\nYARDSTICK_EVERY=%s\nYARDSTICK_DEALS=%s\nCONFIRM_DEALS=%s\nSTART_FROM=%s\n' \
    $DURATION $DEALS $THREADS $YARDSTICK_EVERY $YARDSTICK_DEALS $CONFIRM_DEALS \"\$START_FROM\" > run.env
  sed \"s|@JAVA@|\$(command -v java)|\" /home/ubuntu/keezen-trainer.service \
    | sudo tee /etc/systemd/system/keezen-trainer.service > /dev/null
  rm /home/ubuntu/keezen-trainer.service
  sudo systemctl daemon-reload
  sudo systemctl enable --now keezen-trainer"

sleep 5
if $SSH "systemctl is-active --quiet keezen-trainer"; then
  echo "✅ Training for $DURATION. Check on it with: bot-training/check.sh"
else
  echo "❌ The trainer did not stay up. Its last log lines:"
  $SSH "journalctl -u keezen-trainer -n 30 --no-pager"
  exit 1
fi
